import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;

public class PRAgent extends Agent {

    @Override
    protected void setup() {
        addBehaviour(new PRBehaviour());
    }

    private class PRBehaviour extends OneShotBehaviour {
        @Override
        public void action() {
            DataSet ds = new DataSet();

            PolynomialRegression pr = new PolynomialRegression(ds.getX(), ds.getY());

            double beta0 = pr.getBeta0();
            double beta1 = pr.getBeta1();
            double beta2 = pr.getBeta2();

            System.out.println("Ecuacion: " + pr.equation());

            double yPred1 = pr.predict(3);
            double yPred2 = pr.predict(10);
            double yPred3 = pr.predict(15.8);
            System.out.printf("Prediccion 1: y = %.4f + %.4f * (3) + %.4f * (3)^2 = %.4f%n", beta0, beta1, beta2, yPred1);
            System.out.printf("Prediccion 2: y = %.4f + %.4f * (10) + %.4f * (10)^2 = %.4f%n", beta0, beta1, beta2, yPred2);
            System.out.printf("Prediccion 3: y = %.4f + %.4f * (15.8) + %.4f * (15.8)^2 = %.4f%n", beta0, beta1, beta2, yPred3);

            double rSquared = pr.calculateRSquared();
            System.out.printf("R^2 = %.6f%n", rSquared);

            myAgent.doDelete();
        }
    }

    @Override
    protected void takeDown(){};

}
