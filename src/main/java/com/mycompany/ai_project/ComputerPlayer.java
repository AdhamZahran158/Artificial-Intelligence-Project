package com.mycompany.ai_project;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Classical two-player search, independent of JavaFX. */
public final class ComputerPlayer {
    public enum Level { RANDOM, GREEDY, EASY, MEDIUM, HARD }
    private static final int WIN = 100000;
    private static final int INF = 1000000;
    private static final int WALL_BRANCH = 4;
    public static final long HARD_LIMIT_MS = 1850;
    public static final int MEDIUM_DEPTH = 3;

    public static final class Result {
        public final Move move;
        public final int depth;
        public final long nodes, millis;
        Result(Move move, int depth, long nodes, long millis) {
            this.move=move; this.depth=depth; this.nodes=nodes; this.millis=millis;
        }
    }

    public static final class Weights {
        public final int distance, walls, mobility;
        public Weights(int distance, int walls, int mobility) {
            this.distance=distance; this.walls=walls; this.mobility=mobility;
        }
    }
    public static final Weights DEFAULT_WEIGHTS = new Weights(32,5,2);
    private final Random random;
    private final Weights weights;

    public ComputerPlayer() { this(new Random(), DEFAULT_WEIGHTS); }
    public ComputerPlayer(Random random, Weights weights) {
        this.random=random; this.weights=weights;
    }

    public Result choose(Position state, Level level) {
        return choose(state,level,HARD_LIMIT_MS);
    }

    public Result choose(Position state, Level level, long budgetMs) {
        if (state.players != 2 || state.winner >= 0) throw new IllegalArgumentException("AI requires an active two-player game.");
        long start = System.nanoTime();
        Move fallback = greedy(state);
        if (level == Level.RANDOM) {
            List<Move> moves=state.legalMoves();
            return new Result(moves.get(random.nextInt(moves.size())),0,0,elapsed(start));
        }
        if (level == Level.EASY || level == Level.GREEDY)
            return new Result(fallback,0,0,elapsed(start));
        if (level == Level.MEDIUM) return fixed(state,MEDIUM_DEPTH,false,false);
        Search search = new Search(start + Math.max(1,Math.min(budgetMs,HARD_LIMIT_MS))*1000000L,true,true);
        Move best=fallback;
        int depth=0;
        // Keep the last fully completed iteration, never an incomplete root result.
        for (int d=1; d<=12; d++) {
            try {
                Scored result=search.root(state,d,best);
                best=result.move; depth=d;
                if (Math.abs(result.score)>=WIN-100) break;
            } catch (TimeExpired ignored) { break; }
        }
        return new Result(best,depth,search.nodes,elapsed(start));
    }

    public Result fixed(Position state, int depth, boolean prune, boolean table) {
        long start=System.nanoTime();
        Search s=new Search(Long.MAX_VALUE,prune,table);
        Move move=s.root(state,depth,null).move;
        return new Result(move,depth,s.nodes,elapsed(start));
    }

    private static long elapsed(long start) { return (System.nanoTime()-start)/1000000L; }

    private Move greedy(Position state) {
        List<Move> moves=state.pawnMoves(state.turn);
        int best=Integer.MAX_VALUE;
        List<Move> tied=new ArrayList<>();
        for (Move m:moves) {
            int distance=state.advance(m).distance(state.turn);
            if (distance<best) { best=distance; tied.clear(); }
            if (distance==best) tied.add(m);
        }
        return tied.get(random.nextInt(tied.size()));
    }

    public int evaluate(Position state, int player) {
        int other=1-player;
        if (state.winner==player) return WIN;
        if (state.winner==other) return -WIN;
        return weights.distance*(state.distance(other)-state.distance(player))
                +weights.walls*(state.walls(player)-state.walls(other))
                +weights.mobility*(state.pawnMoves(player).size()-state.pawnMoves(other).size());
    }

    private static final class Scored {
        final Move move; final Position state; final int score;
        Scored(Move move, Position state, int score) { this.move=move;this.state=state;this.score=score; }
    }
    private static final class Entry {
        final int depth, score, bound;
        final Move best;
        Entry(int depth,int score,int bound,Move best) {this.depth=depth;this.score=score;this.bound=bound;this.best=best;}
    }
    private static final class TimeExpired extends RuntimeException {
        @Override public synchronized Throwable fillInStackTrace() {return this;}
    }

    private final class Search {
        final long deadline;
        final boolean pruning, caching;
        final Map<Position,Entry> table=new HashMap<>();
        long nodes;
        Search(long deadline,boolean pruning,boolean caching) {this.deadline=deadline;this.pruning=pruning;this.caching=caching;}
        void checkTime() {
            if (Thread.currentThread().isInterrupted() || System.nanoTime()>=deadline) throw new TimeExpired();
        }

        // All pawn moves are considered. Walls are screened near either pawn,
        // then the four most promising legal walls are kept at each node.
        // This makes depth-three unpruned minimax usable on a 9x9 board.
        List<Scored> candidates(Position state, Move preferred) {
            checkTime();
            List<Scored> moves=new ArrayList<>(), walls=new ArrayList<>();
            int player=state.turn;
            for (Move m:state.pawnMoves(player)) {
                Position next=state.advance(m);
                moves.add(new Scored(m,next,evaluate(next,player)));
            }
            if (state.walls(player)>0) {
                for(int r=0;r<state.size-1;r++) for(int c=0;c<state.size-1;c++) {
                    if (Math.abs(r-state.row(1-player))+Math.abs(c-state.col(1-player))>3
                            && Math.abs(r-state.row(player))+Math.abs(c-state.col(player))>2) continue;
                    checkTime();
                    for (Move.Kind kind:new Move.Kind[]{Move.Kind.HORIZONTAL,Move.Kind.VERTICAL}) {
                        Move m=new Move(kind,r,c);
                        if (state.invalidReason(m)!=null) continue;
                        Position next=state.advance(m);
                        walls.add(new Scored(m,next,evaluate(next,player)));
                    }
                }
            }
            Comparator<Scored> order=Comparator.comparingInt((Scored x)->x.score).reversed();
            walls.sort(order);
            moves.addAll(walls.subList(0,Math.min(WALL_BRANCH,walls.size())));
            moves.sort(order);
            if(preferred!=null)
                for(int i=0;i<moves.size();i++) if(preferred.equals(moves.get(i).move)) {
                    moves.add(0,moves.remove(i)); break;
                }
            return moves;
        }

        Scored root(Position state,int depth,Move preferred) {
            int alpha=-INF;
            Scored best=null;
            for(Scored child:candidates(state,preferred)) {
                checkTime();
                int score=-minimax(child.state,depth-1,-INF,-alpha);
                if(best==null || score>best.score) best=new Scored(child.move,child.state,score);
                alpha=Math.max(alpha,score);
            }
            return best;
        }

        // Negamax is the symmetric form of minimax: values are relative to the side to move.
        int minimax(Position state,int depth,int alpha,int beta) {
            checkTime(); nodes++;
            if(state.winner>=0) return -WIN;
            if(depth==0) return evaluate(state,state.turn);
            int originalAlpha=alpha, originalBeta=beta;
            Entry cached=caching?table.get(state):null;
            if(cached!=null && cached.depth>=depth) {
                if(cached.bound==0) return cached.score;
                if(cached.bound>0) alpha=Math.max(alpha,cached.score);
                else beta=Math.min(beta,cached.score);
                if(alpha>=beta) return cached.score;
            }
            int best=-INF;
            Move bestMove=null;
            for(Scored child:candidates(state,cached==null?null:cached.best)) {
                int score=-minimax(child.state,depth-1,-beta,-alpha);

                if(score>best) {best=score;bestMove=child.move;}
                if(pruning) {
                    alpha=Math.max(alpha,best);
                    if(alpha>=beta) break;
                }
            }
            if(caching && table.size()<100000) {
                int bound=best<=originalAlpha?-1:best>=originalBeta?1:0;
                if(cached==null || cached.depth<=depth) table.put(state,new Entry(depth,best,bound,bestMove));
            }
            return best;
        }
    }
}

