import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;

public class SLRAgent extends Agent {

    @Override
    protected void setup() {
        addBehaviour(new SLRBehaviour());
    }

    private class SLRBehaviour extends OneShotBehaviour {
        @Override
        public void action() {

            DataSet ds = new DataSet();

            SimpleLinearRegression slr = new SimpleLinearRegression(ds.getX(), ds.getY());

            double beta0 = slr.getBeta0();
            double beta1 = slr.getBeta1();

            System.out.println("Ecuacion: " + slr.equation());

            double yPred1 = slr.predict(3);
            double yPred2 = slr.predict(10);
            double yPred3 = slr.predict(15.8);
            System.out.printf("Prediccion 1: y = %.4f + %.4f * (3) = %.4f%n", beta0, beta1, yPred1);
            System.out.printf("Prediccion 2: y = %.4f + %.4f * (10) = %.4f%n", beta0, beta1, yPred2);
            System.out.printf("Prediccion 3: y = %.4f + %.4f * (15.8) = %.4f%n", beta0, beta1, yPred3);

            double rSquared = slr.calculateRSquared();
            System.out.printf("R^2 = %.6f%n", rSquared);

            myAgent.doDelete();
        }
    }

    @Override
    protected void takeDown(){};
}
