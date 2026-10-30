public class DataSet {

    private final double[] x = {1, 2, 3, 4, 5, 6, 7, 8};
    private final double[] y = {5.9, 9.6, 15.9, 21.5, 30.1, 37.6, 48.0, 57.7};

    private final double[][] xMultiple = {
        {1, 2}, {2, 1}, {3, 4}, {4, 3},
        {5, 6}, {6, 5}, {7, 8}, {8, 7}
    };
    private final double[] yMultiple = {13.2, 12.1, 22.9, 22.2, 32.8, 31.9, 43.1, 42.0};

    public double[] getX() { return x; }
    public double[] getY() { return y; }
    public double[][] getXMultiple() { return xMultiple; }
    public double[] getYMultiple() { return yMultiple; }
}
