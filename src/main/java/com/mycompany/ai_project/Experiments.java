package com.mycompany.ai_project;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Reproducible, headless experiments. Outputs raw games and position-level search counts. */
public final class Experiments {
    private static final long SEED=4722026L;
    private static final int MAX_PLIES=200;
    private static final ComputerPlayer.Level[][] PAIRS={
        {ComputerPlayer.Level.EASY,ComputerPlayer.Level.MEDIUM},
        {ComputerPlayer.Level.EASY,ComputerPlayer.Level.HARD},
        {ComputerPlayer.Level.MEDIUM,ComputerPlayer.Level.HARD},
        {ComputerPlayer.Level.RANDOM,ComputerPlayer.Level.HARD}
    };
    public static void main(String[] args)throws Exception{
        // Defaults are the assignment protocol. A reduced budget is ONLY a pilot.
        int games=args.length>0?Integer.parseInt(args[0]):50;
        long budget=args.length>1?Long.parseLong(args[1]):ComputerPlayer.HARD_LIMIT_MS;
        Path dir=Paths.get(args.length>2?args[2]:"experiments/full");
        String selection=args.length>3?args[3]:"all";
        if(games<2||games%2!=0||budget<1||budget>ComputerPlayer.HARD_LIMIT_MS)
            throw new IllegalArgumentException("Use an even game count >=2 and a budget from 1 to 1850 ms.");
        Files.createDirectories(dir);
        if(!selection.equals("matches")&&!selection.startsWith("pair"))pruning(dir,budget);
        if(!selection.equals("pruning"))matches(dir,games,budget,selection);
    }

    private static ComputerPlayer player(long seed){
        return new ComputerPlayer(new Random(seed),ComputerPlayer.DEFAULT_WEIGHTS);
    }
    private static void matches(Path dir,int games,long budget,String selection)throws Exception{
        Path gameFile=dir.resolve("games.csv");
        String header="left,right,game,left_side,winner,plies,hard_moves,hard_depth_sum,hard_max_ms,budget_ms";
        List<String> previous=Files.exists(gameFile)?Files.readAllLines(gameFile,StandardCharsets.UTF_8):new ArrayList<>();
        if(!previous.isEmpty()&&!previous.get(0).equals(header))
            throw new IllegalArgumentException("Unexpected game log format: "+gameFile);
        boolean append=!previous.isEmpty();
        try(PrintWriter raw=new PrintWriter(Files.newBufferedWriter(gameFile,StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND));
            PrintWriter summary=new PrintWriter(Files.newBufferedWriter(dir.resolve("win_rates.csv"),StandardCharsets.UTF_8))){
            if(!append)raw.println(header);
            summary.println("left,right,games,left_wins,right_wins,draws,left_win_pct,right_win_pct,hard_avg_depth,hard_max_ms,budget_ms");
            for(int pair=0;pair<PAIRS.length;pair++){
                if(selection.startsWith("pair")&&!selection.equals("pair"+pair))continue;
                ComputerPlayer.Level left=PAIRS[pair][0],right=PAIRS[pair][1];
                int leftWins=0,rightWins=0,draws=0;
                long hardMoves=0,hardDepth=0,hardMax=0;
                java.util.Map<Integer,String[]> recorded=new java.util.HashMap<>();
                for(int i=1;i<previous.size();i++){
                    String[] row=previous.get(i).split(",");
                    if(row.length!=10)continue;
                    if(row[0].equals(left.name())&&row[1].equals(right.name())){
                        if(Long.parseLong(row[9])!=budget)
                            throw new IllegalArgumentException("Choose a new output folder when changing the Hard budget.");
                        recorded.put(Integer.parseInt(row[2]),row);
                    }
                }
                for(int game=0;game<games;game++){
                    int leftSide=game%2;
                    String[] row=recorded.get(game+1);
                    String winner;int moves,depth;long maxTime;
                    if(row!=null){
                        winner=row[4];moves=Integer.parseInt(row[6]);depth=Integer.parseInt(row[7]);maxTime=Long.parseLong(row[8]);
                        System.out.printf("%s vs %s: %d/%d (resumed %s)%n",left,right,game+1,games,winner);
                    }else{
                        Position state=new Position(9,2,10);
                        ComputerPlayer[] agents={player(SEED+10000L*pair+game*2L),player(SEED+10000L*pair+game*2L+1)};
                        moves=0;depth=0;maxTime=0;
                        while(state.winner<0&&state.ply<MAX_PLIES){
                            ComputerPlayer.Level level=state.turn==leftSide?left:right;
                            ComputerPlayer.Result result=agents[state.turn].choose(state,level,budget);
                            if(level==ComputerPlayer.Level.HARD){moves++;depth+=result.depth;maxTime=Math.max(maxTime,result.millis);}
                            state=state.play(result.move);
                        }
                        winner=state.winner<0?"DRAW":state.winner==leftSide?"LEFT":"RIGHT";
                        raw.printf(java.util.Locale.ROOT,"%s,%s,%d,%d,%s,%d,%d,%d,%d,%d%n",left,right,game+1,leftSide,winner,state.ply,moves,depth,maxTime,budget);
                        raw.flush();
                        System.out.printf("%s vs %s: %d/%d (%s, %d plies)%n",left,right,game+1,games,winner,state.ply);
                    }
                    if(winner.equals("LEFT"))leftWins++;else if(winner.equals("RIGHT"))rightWins++;else draws++;
                    hardMoves+=moves;hardDepth+=depth;hardMax=Math.max(hardMax,maxTime);
                }
                summary.printf(java.util.Locale.ROOT,"%s,%s,%d,%d,%d,%d,%.2f,%.2f,%.3f,%d,%d%n",
                        left,right,games,leftWins,rightWins,draws,100.0*leftWins/games,100.0*rightWins/games,
                        hardMoves==0?0:hardDepth/(double)hardMoves,hardMax,budget);
                summary.flush();
            }
        }
    }
    private static List<Position> positions(){
        List<Position> positions=new ArrayList<>();
        ComputerPlayer random=player(SEED);
        for(int game=0;positions.size()<20;game++){
            Position state=new Position(9,2,10);
            for(int ply=0;ply<20&&state.winner<0;ply++){
                if((ply==1||ply==5||ply==10||ply==15)&&!positions.contains(state)&&positions.size()<20)positions.add(state);
                state=state.play(random.choose(state,ComputerPlayer.Level.RANDOM).move);
            }
        }
        return positions;
    }
    private static void pruning(Path dir,long budget)throws Exception{
        List<Position> sample=positions();
        ComputerPlayer ai=player(SEED);
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(dir.resolve("search.csv"),StandardCharsets.UTF_8));
            PrintWriter example=new PrintWriter(Files.newBufferedWriter(dir.resolve("weights.txt"),StandardCharsets.UTF_8))){
            out.println("position,ply,depth,minimax_nodes,alpha_beta_nodes,table_nodes,minimax_ms,alpha_beta_ms,table_ms,hard_depth,hard_ms,budget_ms");
            boolean found=false;
            for(int i=0;i<sample.size();i++){
                Position s=sample.get(i);
                ComputerPlayer.Result plain=ai.fixed(s,4,false,false);
                ComputerPlayer.Result pruned=ai.fixed(s,4,true,false);
                ComputerPlayer.Result table=ai.fixed(s,4,true,true);
                ComputerPlayer.Result hard=ai.choose(s,ComputerPlayer.Level.HARD,budget);
                out.printf("%d,%d,4,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",i+1,s.ply,plain.nodes,pruned.nodes,table.nodes,
                        plain.millis,pruned.millis,table.millis,hard.depth,hard.millis,budget);
                out.flush();
                if(!found){
                    ComputerPlayer alternate=new ComputerPlayer(new Random(SEED),new ComputerPlayer.Weights(32,40,2));
                    Move before=plain.move,after=alternate.fixed(s,4,false,false).move;
                    if(!before.equals(after)){
                        found=true;
                        example.println("Sample position "+(i+1)+", ply "+s.ply+", to move "+s.turn);
                        for(int p=0;p<2;p++)example.println("Player "+p+": row="+s.row(p)+", col="+s.col(p)+", walls="+s.walls(p)+", BFS distance="+s.distance(p));
                        for(int r=0;r<s.size-1;r++)for(int c=0;c<s.size-1;c++)for(Move.Kind k:new Move.Kind[]{Move.Kind.HORIZONTAL,Move.Kind.VERTICAL})
                            if(s.hasWall(k,r,c))example.println(k+" "+r+" "+c);
                        example.println("Weights (32,5,2): "+before);
                        example.println("Weights (32,40,2): "+after);
                    }
                }
            }
            if(!found)example.println("No changed decision found in the sampled positions.");
        }
    }
}


