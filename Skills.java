package speedmod;


public class Skills {
    public static final String[] NAME = {"water", "wall", "phase", "slow", "throw", "punch", "remnant", "stop"};
    public static final int[] PARENT = {-1, 0, 1, 1, -1, 4, 2, 3};
    public static final int[] COST = {1, 1, 2, 2, 1, 1, 3, 3};
    public static final int[][] POS = {{-60, -45}, {-60, -10}, {-95, 25}, {-25, 25}, {60, -45}, {60, -10}, {-95, 60}, {-25, 60}};

    public static int spent(int mask) {
        int s = 0;
        for (int i = 0; i < COST.length; i++) if ((mask & 1 << i) != 0) s += COST[i];
        return s;
    }
}
