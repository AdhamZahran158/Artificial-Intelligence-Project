package com.mycompany.ai_project;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Match settings and a replayable timeline, including the redo branch. */
public final class Match {
    public enum Mode { LOCAL, COMPUTER, FOUR }
    public final Mode mode;
    public final ComputerPlayer.Level level;
    private final List<Position> states=new ArrayList<>();
    private final List<Move> moves=new ArrayList<>();
    private int cursor;

    public Match(Mode mode,ComputerPlayer.Level level,int size,int walls) {
        this.mode=mode;this.level=level;
        states.add(new Position(size,mode==Mode.FOUR?4:2,walls));
    }
    public Position position(){return states.get(cursor);}
    public boolean canUndo(){return cursor>0;}
    public boolean canRedo(){return cursor<moves.size();}
    public boolean computerTurn(){return mode==Mode.COMPUTER && position().turn==1 && position().winner<0;}
    public void play(Move move){
        Position next=position().play(move);
        while(moves.size()>cursor){moves.remove(moves.size()-1);states.remove(states.size()-1);}
        moves.add(move);states.add(next);cursor++;
    }
    public void undo(){if(canUndo())cursor--;}
    public void redo(){if(canRedo())cursor++;}
    public void save(Path path)throws IOException{
        List<String> lines=new ArrayList<>();
        Position base=states.get(0);
        lines.add("CROSSING 1");
        lines.add(mode+" "+level+" "+base.size+" "+base.initialWalls+" "+cursor);
        for(Move m:moves)lines.add(m.toString());
        Files.write(path,lines,StandardCharsets.UTF_8);
    }
    public static Match load(Path path)throws IOException{
        try{
            List<String> lines=Files.readAllLines(path,StandardCharsets.UTF_8);
            if(lines.size()<2 || !lines.get(0).equals("CROSSING 1") || lines.size()>10000)
                throw new IllegalArgumentException();
            String[] config=lines.get(1).trim().split(" +");
            if(config.length!=5)throw new IllegalArgumentException();
            Match match=new Match(Mode.valueOf(config[0]),ComputerPlayer.Level.valueOf(config[1]),
                    Integer.parseInt(config[2]),Integer.parseInt(config[3]));
            int index=Integer.parseInt(config[4]);
            for(int i=2;i<lines.size();i++){
                String[] m=lines.get(i).trim().split(" +");
                if(m.length!=3)throw new IllegalArgumentException();
                match.play(new Move(Move.Kind.valueOf(m[0]),Integer.parseInt(m[1]),Integer.parseInt(m[2])));
            }
            if(index<0 || index>match.moves.size())throw new IllegalArgumentException();
            match.cursor=index;
            return match;
        }catch(RuntimeException e){throw new IOException("This file is not a valid saved match.",e);}
    }
}
