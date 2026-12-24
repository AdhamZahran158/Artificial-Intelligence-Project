package com.mycompany.ai_project;

import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.List;
import java.util.function.Consumer;

/** Board renderer and hit testing share the same geometry, including on resize. */
final class BoardView extends Canvas {
    static final Color[] COLORS={Color.web("#2D766C"),Color.web("#B5513E"),Color.web("#607BA9"),Color.web("#B88735")};
    private Position state;
    private Move.Kind tool=Move.Kind.PAWN;
    private Move hover;
    private boolean interactive;
    private final Consumer<Move> action;
    private double left,top,step,tile;

    BoardView(Consumer<Move> action){
        this.action=action;
        widthProperty().addListener((o,a,b)->draw());
        heightProperty().addListener((o,a,b)->draw());
        setOnMouseMoved(e->{
            Move next=hit(e.getX(),e.getY());
            if(!java.util.Objects.equals(next,hover)){hover=next;draw();}
        });
        setOnMouseExited(e->{hover=null;draw();});
        setOnMouseClicked(e->{
            if(e.getButton()==MouseButton.PRIMARY && interactive){
                Move m=hit(e.getX(),e.getY());
                if(m!=null)action.accept(m);
            }
        });
    }

    void update(Position state,Move.Kind tool,boolean interactive){
        this.state=state;this.tool=tool;this.interactive=interactive;hover=null;draw();
    }

    private Move hit(double x,double y){
        if(!interactive || state==null || step<=0)return null;
        if(tool==Move.Kind.PAWN){
            int c=(int)Math.floor((x-left)/step),r=(int)Math.floor((y-top)/step);
            return state.inside(r,c)?new Move(tool,r,c):null;
        }
        int c=(int)Math.round((x-left)/step-1),r=(int)Math.round((y-top)/step-1);
        return r>=0&&c>=0&&r<state.size-1&&c<state.size-1?new Move(tool,r,c):null;
    }

    private void draw(){
        GraphicsContext g=getGraphicsContext2D();
        double w=getWidth(),h=getHeight();
        g.clearRect(0,0,w,h);
        if(state==null||w<80||h<80)return;
        int n=state.size;
        double span=Math.min(w,h)-78;
        step=span/n; tile=step*.82;
        left=(w-span)/2; top=(h-span)/2;
        g.setFill(Color.web("#897961",.18));g.fillRoundRect(left-18,top-16,span+36,span+36,20,20);
        g.setFill(new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,
                new Stop(0,Color.web("#D7C7AC")),new Stop(1,Color.web("#BCAF94"))));
        g.fillRoundRect(left-17,top-20,span+34,span+34,19,19);
        g.setFill(Color.web("#A99A80"));g.fillRoundRect(left-7,top-7,span+14,span+14,9,9);
        g.setFont(Font.font("Segoe UI",FontWeight.SEMI_BOLD,10));
        g.setTextAlign(TextAlignment.CENTER);g.setTextBaseline(VPos.CENTER);
        g.setFill(Color.web("#70604E"));
        for(int c=0;c<n;c++)g.fillText(String.valueOf((char)('A'+c)),left+(c+.5)*step,top-13);
        for(int r=0;r<n;r++)g.fillText(String.valueOf(r+1),left-13,top+(r+.5)*step);
        List<Move> legal=interactive&&tool==Move.Kind.PAWN?state.pawnMoves(state.turn):java.util.Collections.emptyList();
        for(int r=0;r<n;r++)for(int c=0;c<n;c++){
            double x=left+c*step+(step-tile)/2,y=top+r*step+(step-tile)/2;
            Color base=Color.web((r+c)%2==0?"#F5E9D0":"#EEE0C5");
            g.setFill(Color.web("#82745C",.25));g.fillRoundRect(x,y+2,tile,tile,5,5);
            g.setFill(base);g.fillRoundRect(x,y,tile,tile,5,5);
            for(int p=0;p<state.players;p++)if(state.goal(p,r,c)){
                g.setFill(COLORS[p].deriveColor(0,1,1,.17));
                if(p<=1)g.fillRoundRect(x+3,p==0?y+3:y+tile-6,tile-6,3,2,2);
                else g.fillRoundRect(p==2?x+tile-6:x+3,y+3,3,tile-6,2,2);
            }
            Move m=new Move(Move.Kind.PAWN,r,c);
            if(legal.contains(m)){
                boolean over=m.equals(hover);
                g.setFill(COLORS[state.turn].deriveColor(0,1,1,over?.35:.16));
                g.fillRoundRect(x+1,y+1,tile-2,tile-2,5,5);
                g.setStroke(COLORS[state.turn].deriveColor(0,1,1,.65));
                g.setLineWidth(1.3);g.strokeRoundRect(x+2,y+2,tile-4,tile-4,5,5);
                g.setFill(COLORS[state.turn]);double d=step*.14;
                g.fillOval(x+(tile-d)/2,y+(tile-d)/2,d,d);
            }
        }
        for(int r=0;r<n-1;r++)for(int c=0;c<n-1;c++){
            if(state.hasWall(Move.Kind.HORIZONTAL,r,c))wall(g,new Move(Move.Kind.HORIZONTAL,r,c),Color.web("#5A4231"),false);
            if(state.hasWall(Move.Kind.VERTICAL,r,c))wall(g,new Move(Move.Kind.VERTICAL,r,c),Color.web("#5A4231"),false);
        }
        if(interactive&&hover!=null&&hover.isWall()){
            boolean valid=state.invalidReason(hover)==null;
            wall(g,hover,valid?COLORS[state.turn]:Color.web("#D84343"),true);
        }
        for(int p=0;p<state.players;p++)pawn(g,p);
    }

    private void wall(GraphicsContext g,Move m,Color color,boolean preview){
        double t=step*.145,len=step*1.84;
        double x=left+(m.col+1)*step,y=top+(m.row+1)*step;
        boolean horizontal=m.kind==Move.Kind.HORIZONTAL;
        double wx=horizontal?x-len/2:x-t/2,wy=horizontal?y-t/2:y-len/2;
        double ww=horizontal?len:t,wh=horizontal?t:len;
        g.setFill(Color.web("#493B2B",preview?.12:.38));g.fillRoundRect(wx+1,wy+2,ww,wh,5,5);
        g.setFill(preview?color.deriveColor(0,1,1,.75):color);
        g.fillRoundRect(wx,wy,ww,wh,5,5);
        g.setStroke(color.brighter());g.setLineWidth(1);
        g.strokeRoundRect(wx+.5,wy+.5,ww-1,wh-1,4,4);
    }

    private void pawn(GraphicsContext g,int p){
        double x=left+(state.col(p)+.5)*step,y=top+(state.row(p)+.5)*step;
        double d=tile*.7;
        Color color=COLORS[p];
        if(state.turn==p&&state.winner<0){
            g.setStroke(color.deriveColor(0,1,1,.6));g.setLineWidth(2);
            g.strokeOval(x-d*.64,y-d*.64,d*1.28,d*1.28);
        }
        g.setFill(Color.web("#342D25",.27));g.fillOval(x-d/2+1,y-d/2+4,d,d);
        g.setFill(color.darker());g.fillOval(x-d/2,y-d/2,d,d);
        g.setFill(new LinearGradient(0,0,0,1,true,CycleMethod.NO_CYCLE,
                new Stop(0,color.brighter()),new Stop(1,color)));
        g.fillOval(x-d*.46,y-d*.49,d*.92,d*.88);
        g.setStroke(Color.web("#FFFFFF",.28));g.setLineWidth(1.5);
        g.strokeOval(x-d*.35,y-d*.38,d*.7,d*.7);
        g.setFill(Color.web("#FFFFFF",.88));g.setFont(Font.font("Segoe UI",FontWeight.BOLD,Math.max(10,d*.4)));
        g.setTextAlign(TextAlignment.CENTER);g.setTextBaseline(VPos.CENTER);
        g.fillText(String.valueOf(p+1),x,y-1);
    }
}
