import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;

public class MLRAgent extends Agent {

    @Override
    protected void setup() {
        addBehaviour(new MLRBehaviour());
    }

    private class MLRBehaviour extends OneShotBehaviour {
        @Override
        public void action() {
            DataSet ds = new DataSet();

            MultipleLinearRegression mlr =
                    new MultipleLinearRegression(ds.getXMultiple(), ds.getYMultiple());

            double beta0 = mlr.getBeta0();
            double beta1 = mlr.getBeta1();
            double beta2 = mlr.getBeta2();

            System.out.println("Ecuacion: " + mlr.equation());

            double yPred1 = mlr.predict(new double[]{3, 4});
            double yPred2 = mlr.predict(new double[]{10, 9});
            double yPred3 = mlr.predict(new double[]{2.5, 7});
            System.out.printf("Prediccion 1: y = %.4f + %.4f * (3) + %.4f * (4) = %.4f%n", beta0, beta1, beta2, yPred1);
            System.out.printf("Prediccion 2: y = %.4f + %.4f * (10) + %.4f * (9) = %.4f%n", beta0, beta1, beta2, yPred2);
            System.out.printf("Prediccion 3: y = %.4f + %.4f * (2.5) + %.4f * (7) = %.4f%n", beta0, beta1, beta2, yPred3);

            double rSquared = mlr.calculateRSquared();
            System.out.printf("R^2 = %.6f%n", rSquared);

            myAgent.doDelete();
        }
    }

    @Override
    protected void takeDown(){};
}
