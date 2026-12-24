package com.mycompany.ai_project;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Immutable game position. Every transition is checked before it is committed. */
public final class Position {
    public final int size, players, initialWalls, turn, winner, ply;
    private final int[] pawns, stock;
    private final int[] distances;
    private final boolean[] horizontal, vertical;
    private static final int[][] DIRECTIONS = {{-1,0},{1,0},{0,-1},{0,1}};

    public Position(int size, int players, int walls) {
        if (size < 5 || size > 13 || size % 2 == 0 || (players != 2 && players != 4)
                || walls < 0 || walls > 20) throw new IllegalArgumentException("Invalid game setup.");
        this.size = size;
        this.players = players;
        initialWalls = walls;
        turn = 0;
        winner = -1;
        ply = 0;
        int mid = size / 2;
        pawns = players == 2 ? new int[]{(size-1)*size+mid, mid}
                : new int[]{(size-1)*size+mid, mid, mid*size, mid*size+size-1};
        stock = new int[players];
        distances = new int[players]; Arrays.fill(distances,-2);
        Arrays.fill(stock, walls);
        horizontal = new boolean[(size-1)*(size-1)];
        vertical = new boolean[horizontal.length];
    }

    private Position(Position old, int[] pawns, int[] stock, boolean[] h, boolean[] v, int winner) {
        size = old.size; players = old.players; initialWalls = old.initialWalls;
        turn = (old.turn + 1) % players; ply = old.ply + 1; this.winner = winner;
        this.pawns = pawns; this.stock = stock; horizontal = h; vertical = v;
        distances = new int[players]; Arrays.fill(distances,-2);
    }

    public int row(int player) { return pawns[player] / size; }
    public int col(int player) { return pawns[player] % size; }
    public int walls(int player) { return stock[player]; }
    public boolean inside(int r, int c) { return r >= 0 && c >= 0 && r < size && c < size; }
    private int anchor(int r, int c) { return r*(size-1)+c; }
    public boolean hasWall(Move.Kind kind, int r, int c) {
        if (r < 0 || c < 0 || r >= size-1 || c >= size-1) return false;
        return kind == Move.Kind.HORIZONTAL ? horizontal[anchor(r,c)]
                : kind == Move.Kind.VERTICAL && vertical[anchor(r,c)];
    }

    public boolean goal(int player, int r, int c) {
        switch (player) {
            case 0: return r == 0;
            case 1: return r == size-1;
            case 2: return c == size-1;
            default: return c == 0;
        }
    }

    private boolean open(int r, int c, int nr, int nc, boolean[] h, boolean[] v) {
        if (!inside(nr,nc)) return false;
        if (r != nr) {
            int a = Math.min(r,nr);
            return !(c < size-1 && h[anchor(a,c)]) && !(c > 0 && h[anchor(a,c-1)]);
        }
        int a = Math.min(c,nc);
        return !(r < size-1 && v[anchor(r,a)]) && !(r > 0 && v[anchor(r-1,a)]);
    }

    private boolean occupied(int r, int c) {
        int cell = r*size+c;
        for (int pawn : pawns) if (pawn == cell) return true;
        return false;
    }

    public List<Move> pawnMoves(int player) {
        List<Move> moves = new ArrayList<>(8);
        int r = row(player), c = col(player);
        for (int[] d : DIRECTIONS) {
            int nr = r+d[0], nc = c+d[1];
            if (!open(r,c,nr,nc,horizontal,vertical)) continue;
            if (!occupied(nr,nc)) {
                addPawn(moves,nr,nc);
                continue;
            }
            int jr = nr+d[0], jc = nc+d[1];
            if (open(nr,nc,jr,jc,horizontal,vertical) && !occupied(jr,jc)) {
                addPawn(moves,jr,jc);
            } else {
                for (int side : new int[]{-1,1}) {
                    int sr = nr+side*d[1], sc = nc+side*d[0];
                    if (open(nr,nc,sr,sc,horizontal,vertical) && !occupied(sr,sc))
                        addPawn(moves,sr,sc);
                }
            }
        }
        return moves;
    }

    private void addPawn(List<Move> moves, int r, int c) {
        Move m = new Move(Move.Kind.PAWN,r,c);
        if (!moves.contains(m)) moves.add(m);
    }

    public boolean wallFits(Move m) {
        int r = m.row, c = m.col;
        if (!m.isWall() || r < 0 || c < 0 || r >= size-1 || c >= size-1) return false;
        if (horizontal[anchor(r,c)] || vertical[anchor(r,c)]) return false;
        if (m.kind == Move.Kind.HORIZONTAL)
            return !hasWall(m.kind,r,c-1) && !hasWall(m.kind,r,c+1);
        return !hasWall(m.kind,r-1,c) && !hasWall(m.kind,r+1,c);
    }

    /** BFS ignores pawn occupancy: the path rule concerns permanent barriers only. */
    private int distance(int player, boolean[] h, boolean[] v) {
        int[] queue = new int[size*size], dist = new int[size*size];
        Arrays.fill(dist,-1);
        int head = 0, tail = 0, start = pawns[player];
        queue[tail++] = start; dist[start] = 0;
        while (head < tail) {
            int cell = queue[head++], r = cell/size, c = cell%size;
            if (goal(player,r,c)) return dist[cell];
            for (int[] d : DIRECTIONS) {
                int nr = r+d[0], nc = c+d[1], next = nr*size+nc;
                if (open(r,c,nr,nc,h,v) && dist[next] < 0) {
                    dist[next] = dist[cell]+1;
                    queue[tail++] = next;
                }
            }
        }
        return -1;
    }

    public int distance(int player) { if (distances[player] == -2) distances[player] = distance(player,horizontal,vertical); return distances[player]; }

    public String invalidReason(Move m) {
        if (winner >= 0) return "This match is over.";
        if (!m.isWall()) return pawnMoves(turn).contains(m) ? null : "That square is not reachable.";
        if (stock[turn] == 0) return "No walls remaining.";
        if (!wallFits(m)) return "Walls cannot overlap or cross.";
        boolean[] h = horizontal.clone(), v = vertical.clone();
        (m.kind == Move.Kind.HORIZONTAL ? h : v)[anchor(m.row,m.col)] = true;
        for (int p=0; p<players; p++) if (distance(p,h,v) < 0)
            return "Every player needs an open route to the finish.";
        return null;
    }

    public Position play(Move m) {
        String reason = invalidReason(m);
        if (reason != null) throw new IllegalArgumentException(reason);
        return advance(m);
    }

    // Used only after a move has been generated and validated by this position.
    Position advance(Move m) {
        if (!m.isWall()) {
            int[] next = pawns.clone();
            next[turn] = m.row*size+m.col;
            return new Position(this,next,stock,horizontal,vertical,goal(turn,m.row,m.col) ? turn : -1);
        }
        int[] next = stock.clone(); next[turn]--;
        boolean[] h = horizontal, v = vertical;
        if (m.kind == Move.Kind.HORIZONTAL) { h = h.clone(); h[anchor(m.row,m.col)] = true; }
        else { v = v.clone(); v[anchor(m.row,m.col)] = true; }
        return new Position(this,pawns,next,h,v,-1);
    }

    public List<Move> legalMoves() {
        List<Move> result = new ArrayList<>();
        if (winner >= 0) return result;
        result.addAll(pawnMoves(turn));
        if (stock[turn] > 0) for (int r=0;r<size-1;r++) for (int c=0;c<size-1;c++)
            for (Move.Kind k : new Move.Kind[]{Move.Kind.HORIZONTAL,Move.Kind.VERTICAL}) {
                Move m = new Move(k,r,c);
                if (invalidReason(m) == null) result.add(m);
            }
        return result;
    }

    @Override public boolean equals(Object other) {
        if (!(other instanceof Position)) return false;
        Position p = (Position) other;
        return size==p.size && players==p.players && turn==p.turn && winner==p.winner
                && Arrays.equals(pawns,p.pawns) && Arrays.equals(stock,p.stock)
                && Arrays.equals(horizontal,p.horizontal) && Arrays.equals(vertical,p.vertical);
    }

    @Override public int hashCode() {
        int hash = 31*(31*size+players)+turn;
        hash = 31*hash+Arrays.hashCode(pawns);
        hash = 31*hash+Arrays.hashCode(stock);
        hash = 31*hash+Arrays.hashCode(horizontal);
        return 31*hash+Arrays.hashCode(vertical);
    }
}

