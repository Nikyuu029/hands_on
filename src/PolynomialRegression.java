public class PolynomialRegression extends LeastSquaresRegressor {

    private final int degree;

    public PolynomialRegression(double[] x, double[] y) {
        this(x, y, 2);
    }

    public PolynomialRegression(double[] x, double[] y, int degree) {
        this.degree = degree;
        double[][] d = new double[x.length][];
        for (int i = 0; i < x.length; i++) d[i] = row(x[i]);
        fitDesign(d, y);
    }

    private double[] row(double x) {
        double[] r = new double[degree + 1];
        for (int j = 0; j <= degree; j++) r[j] = Math.pow(x, j);
        return r;
    }

    public double getBeta0() { return beta[0]; }
    public double getBeta1() { return beta[1]; }
    public double getBeta2() { return beta[2]; }

    public double predict(double x) { return predictRow(row(x)); }

    @Override
    public String equation() {
        StringBuilder sb = new StringBuilder("y = " + String.format("%.4f", beta[0]));
        for (int j = 1; j <= degree; j++)
            sb.append(term(beta[j], j == 1 ? "x" : "x^" + j));
        return sb.toString();
    }
}
