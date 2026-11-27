package sma;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class AgenteMonteCarlo extends Agent {

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Agente Monte Carlo");
        addBehaviour(new CyclicBehaviour() {
            private final MessageTemplate plantilla =
                    MessageTemplate.MatchPerformative(ACLMessage.REQUEST);

            @Override
            public void action() {
                ACLMessage msg = myAgent.receive(plantilla);
                if (msg == null) { block(); return; }

                ACLMessage resp = msg.createReply();
                try {
                    String resultado = ejecutarHitOrMiss(msg.getContent());
                    resp.setPerformative(ACLMessage.INFORM);
                    resp.setContent(resultado);
                    System.out.println("[" + getLocalName() + "] Simulación terminada");
                } catch (Exception e) {
                    resp.setPerformative(ACLMessage.FAILURE);
                    resp.setContent(e.getMessage());
                }
                myAgent.send(resp);
            }
        });
    }

    private static double potencia(double t, double pMax, double duracion) {
        return pMax * Math.sin(Math.PI * t / duracion);
    }

    private String ejecutarHitOrMiss(String contenido) {
        Map<String, String> p = parsear(contenido);
        double pMax = requerido(p, "p_max");
        double T = requerido(p, "duracion");
        long N = (long) requerido(p, "n_puntos");
        if (pMax <= 0 || T <= 0 || N < 1) {
            throw new IllegalArgumentException("p_max, duracion y n_puntos deben ser positivos.");
        }
        Random rnd = p.containsKey("semilla") ? new Random(Long.parseLong(p.get("semilla").trim())) : new Random();

        long aciertos = 0;
        for (long i = 0; i < N; i++) {
            double t = rnd.nextDouble() * T;
            double y = rnd.nextDouble() * pMax;
            if (y <= potencia(t, pMax, T)) aciertos++;
        }

        double areaCaja = T * pMax;
        double prop = (double) aciertos / N;
        double energia = prop * areaCaja;
        double error = areaCaja * Math.sqrt(prop * (1 - prop) / N);   // error estándar
        double exacta = 2 * pMax * T / Math.PI;     // referencia analítica

        StringBuilder sb = new StringBuilder();
        sb.append("Método: Monte Carlo\n");
        sb.append(String.format(Locale.US, "Perfil: P(t) = %.2f * sin(pi*t/%.2f)  [W]%n", pMax, T));
        sb.append(String.format(Locale.US, "Puntos simulados N = %d | Aciertos = %d (%.4f)%n", N, aciertos, prop));
        sb.append(String.format(Locale.US, "Energía total estimada = %.4f J%n", energia));
        sb.append(String.format(Locale.US, "Error estándar        = %.4f J (IC 95%%: [%.2f, %.2f] J)%n",
                error, energia - 1.96 * error, energia + 1.96 * error));
        sb.append(String.format(Locale.US, "Valor analítico (ref.) = %.4f J", exacta));
        return sb.toString();
    }

    private Map<String, String> parsear(String contenido) {
        Map<String, String> m = new HashMap<>();
        for (String linea : contenido.split("\\R")) {
            linea = linea.trim();
            if (linea.isEmpty() || linea.startsWith("#")) continue;
            int i = linea.indexOf('=');
            if (i < 0) throw new IllegalArgumentException("La linea tiene que ser clave valor" + linea);
            m.put(linea.substring(0, i).trim().toLowerCase(), linea.substring(i + 1).trim());
        }
        return m;
    }

    private double requerido(Map<String, String> m, String clave) {
        String v = m.get(clave);
        if (v == null) throw new IllegalArgumentException("Falta el parámetro '" + clave + "'.");
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor no numérico para '" + clave + "': " + v);
        }
    }
}
