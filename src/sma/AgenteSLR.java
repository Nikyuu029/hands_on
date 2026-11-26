package sma;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * AGENTE 2: ANÁLISIS PREDICTIVO.
 * Especialista en datos históricos. Implementa Regresión Lineal Simple (SLR):
 *      y = b0 + b1 * x      (mínimos cuadrados ordinarios)
 * Devuelve la ecuación ajustada, R^2 y 5 predicciones.
 */
public class AgenteSLR extends Agent {

    private static final int N_PREDICCIONES = 5;

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Agente Predictivo (SLR) listo.");
        addBehaviour(new CyclicBehaviour() {
            private final MessageTemplate plantilla =
                    MessageTemplate.MatchPerformative(ACLMessage.REQUEST);

            @Override
            public void action() {
                ACLMessage msg = myAgent.receive(plantilla);
                if (msg == null) { block(); return; }

                ACLMessage resp = msg.createReply();   // conserva conversationId y receptor
                try {
                    String resultado = ejecutarSLR(msg.getContent());
                    resp.setPerformative(ACLMessage.INFORM);
                    resp.setContent(resultado);
                    System.out.println("[" + getLocalName() + "] Regresión calculada, enviando INFORM.");
                } catch (Exception e) {
                    resp.setPerformative(ACLMessage.FAILURE);
                    resp.setContent(e.getMessage());
                }
                myAgent.send(resp);
            }
        });
    }

    private String ejecutarSLR(String contenido) {
        // ---- Lectura de datos ----
        List<double[]> puntos = new ArrayList<>();
        String encabezadoX = "x", encabezadoY = "y";
        boolean primera = true;

        for (String linea : contenido.split("\\R")) {
            linea = linea.trim();
            if (linea.isEmpty() || linea.startsWith("#")) continue;
            String[] c = linea.split("[,;\\t]");
            if (c.length != 2) throw new IllegalArgumentException("Se esperaban 2 columnas: " + linea);
            try {
                puntos.add(new double[] { Double.parseDouble(c[0].trim()), Double.parseDouble(c[1].trim()) });
            } catch (NumberFormatException e) {
                if (primera) { encabezadoX = c[0].trim(); encabezadoY = c[1].trim(); }
                else throw new IllegalArgumentException("Valor no numérico en: " + linea);
            }
            primera = false;
        }
        int n = puntos.size();
        if (n < 3) throw new IllegalArgumentException("Se necesitan al menos 3 observaciones.");

        // ---- Mínimos cuadrados ----
        double sx = 0, sy = 0, sxy = 0, sxx = 0;
        for (double[] p : puntos) {
            sx += p[0]; sy += p[1]; sxy += p[0] * p[1]; sxx += p[0] * p[0];
        }
        double den = n * sxx - sx * sx;
        if (Math.abs(den) < 1e-12) throw new IllegalArgumentException("Todos los valores de x son iguales.");

        double b1 = (n * sxy - sx * sy) / den;
        double b0 = (sy - b1 * sx) / n;

        // ---- R^2 ----
        double media = sy / n, ssTot = 0, ssRes = 0;
        for (double[] p : puntos) {
            double est = b0 + b1 * p[0];
            ssRes += (p[1] - est) * (p[1] - est);
            ssTot += (p[1] - media) * (p[1] - media);
        }
        double r2 = (ssTot == 0) ? 1.0 : 1.0 - ssRes / ssTot;

        // ---- Predicciones: 5 valores futuros siguiendo el paso medio de x ----
        double xIni = puntos.get(0)[0];
        double xFin = puntos.get(n - 1)[0];
        double paso = (xFin - xIni) / (n - 1);
        if (paso == 0) paso = 1;

        StringBuilder sb = new StringBuilder();
        sb.append("Modelo: Regresión Lineal Simple (SLR)\n");
        sb.append(String.format(Locale.US, "Observaciones: %d%n", n));
        sb.append(String.format(Locale.US, "Ecuación ajustada: %s = %.4f %s %.4f * %s%n",
                encabezadoY, b0, b1 >= 0 ? "+" : "-", Math.abs(b1), encabezadoX));
        sb.append(String.format(Locale.US, "R^2 = %.4f%n%n", r2));
        sb.append(String.format(Locale.US, "Predicciones (%d):%n", N_PREDICCIONES));
        for (int k = 1; k <= N_PREDICCIONES; k++) {
            double x = xFin + k * paso;
            sb.append(String.format(Locale.US, "  %d) %s = %.4f  ->  %s = %.4f%n",
                    k, encabezadoX, x, encabezadoY, b0 + b1 * x));
        }
        return sb.toString().stripTrailing();
    }
}
