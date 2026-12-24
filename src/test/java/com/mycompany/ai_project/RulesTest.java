package com.mycompany.ai_project;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** Dependency-free regression suite, run with the test script. */
public final class RulesTest {
    private static int checks;
    private static void check(boolean value,String message){
        checks++;if(!value)throw new AssertionError(message);
    }
    private static Move p(int r,int c){return new Move(Move.Kind.PAWN,r,c);}
    private static Move h(int r,int c){return new Move(Move.Kind.HORIZONTAL,r,c);}
    private static Move v(int r,int c){return new Move(Move.Kind.VERTICAL,r,c);}
    public static void main(String[] args)throws Exception{
        Position s=new Position(9,2,10);
        check(s.row(0)==8&&s.col(0)==4&&s.row(1)==0,"initial pawn positions");
        check(s.distance(0)==8&&s.distance(1)==8,"initial BFS");
        check(s.legalMoves().size()==131,"initial legal moves");
        check(s.invalidReason(p(7,3))!=null,"no ordinary diagonal");
        Position wall=s.play(h(7,3));
        check(wall.walls(0)==9&&s.walls(0)==10,"immutable stock");
        check(wall.invalidReason(v(7,3))!=null,"crossing wall");
        check(wall.invalidReason(h(7,4))!=null,"overlapping wall");
        check(wall.invalidReason(h(7,5))==null,"end-to-end walls");
        check(!wall.pawnMoves(0).contains(p(7,4)),"wall blocks pawn");
        Position jump=s.play(p(7,4)).play(p(1,4)).play(p(6,4)).play(p(2,4)).play(p(5,4)).play(p(3,4)).play(p(4,4));
        check(jump.pawnMoves(1).contains(p(5,4)),"straight jump");
        check(!jump.pawnMoves(1).contains(p(4,3)),"diagonal unavailable with straight jump");
        Position diagonal=s.play(h(4,3)).play(p(1,4)).play(p(7,4)).play(p(2,4)).play(p(6,4)).play(p(3,4)).play(p(5,4)).play(p(4,4));
        // Pawns adjacent across a wall cannot jump or sidestep through that wall.
        check(!diagonal.pawnMoves(0).contains(p(3,4)),"wall between pawns");
        Position d=s.play(h(4,3)).play(p(1,4)).play(p(7,4)).play(p(2,4)).play(p(6,4)).play(p(3,4)).play(p(5,4)).play(p(3,3));
        check(d.winner==-1,"ongoing game");
        // Place a wall behind the adjacent pawn and check both detours.
        Position blocked=jump.play(h(4,3));
        check(blocked.pawnMoves(0).contains(p(2,4)),"straight jump in opposite direction");
        check(blocked.pawnMoves(1).contains(p(4,3)) && blocked.pawnMoves(1).contains(p(4,5)), "both diagonal detours behind a blocked jump");
        Position edge=new Position(5,2,10).play(p(3,2)).play(p(0,1)).play(p(2,2)).play(p(0,2)).play(p(1,2));
        check(edge.pawnMoves(0).contains(p(0,1))&&edge.pawnMoves(0).contains(p(0,3)), "diagonal detours at board edge");
        Position won=edge.play(p(0,1)).play(p(0,2));
        check(won.winner==0&&won.legalMoves().isEmpty(),"win and game-over lock");
        Position side=s.play(h(2,3)).play(p(1,4)).play(p(7,4)).play(p(2,4)).play(p(6,4)).play(p(2,5));
        check(side.winner==-1,"wall detour");
        Position small=new Position(5,2,10);
        Position trap=small.play(h(3,0)).play(h(3,2));
        check(trap.invalidReason(v(3,3))!=null,"path closure or wall overlap rejected");
        boolean foundPathRule=false;
        Random rng=new Random(18);
        for(int g=0;g<25;g++){
            Position a=new Position(5,2,10);
            for(int turn=0;turn<20&&a.winner<0;turn++){
                for(int r=0;r<4;r++)for(int c=0;c<4;c++)for(Move.Kind k:new Move.Kind[]{Move.Kind.HORIZONTAL,Move.Kind.VERTICAL}){
                    Move m=new Move(k,r,c);
                    String reason=a.invalidReason(m);
                    if(reason!=null&&reason.startsWith("Every"))foundPathRule=true;
                }
                java.util.List<Move> legal=a.legalMoves();
                a=a.play(legal.get(rng.nextInt(legal.size())));
                check(a.distance(0)>=0&&a.distance(1)>=0,"path invariant");
            }
        }
        check(foundPathRule,"BFS rejects at least one geometrically valid closure");
        Position four=new Position(7,4,5);
        for(int i=0;i<4;i++){check(four.turn==i,"four-player turn order");four=four.play(four.pawnMoves(i).get(0));}
        for(int i=0;i<4;i++)check(four.distance(i)>=0,"four-player BFS");
        Match game=new Match(Match.Mode.LOCAL,ComputerPlayer.Level.EASY,9,10);
        game.play(p(7,4));game.play(h(0,3));game.undo();
        Path tmp=Files.createTempFile("crossing-test",".crossing");
        try{
            game.save(tmp);Match loaded=Match.load(tmp);
            check(loaded.position().equals(game.position())&&loaded.canRedo(),"save/load with redo");
            loaded.redo();game.redo();check(loaded.position().equals(game.position()),"redo");
            loaded.undo();loaded.play(p(1,4));check(!loaded.canRedo(),"new branch clears redo");
        }finally{Files.deleteIfExists(tmp);}
        for(ComputerPlayer.Level l:new ComputerPlayer.Level[]{ComputerPlayer.Level.EASY,ComputerPlayer.Level.MEDIUM,ComputerPlayer.Level.HARD}){
            ComputerPlayer.Result a=new ComputerPlayer(new Random(1),ComputerPlayer.DEFAULT_WEIGHTS).choose(s,l);
            check(s.invalidReason(a.move)==null,l+" legal");
            if(l==ComputerPlayer.Level.MEDIUM)check(a.depth>=3,"medium depth");
            if(l==ComputerPlayer.Level.HARD)check(a.millis<2000,"hard deadline");
            System.out.println(l+" depth="+a.depth+" nodes="+a.nodes+" ms="+a.millis);
        }
        System.out.println("Passed "+checks+" checks.");
    }
}

