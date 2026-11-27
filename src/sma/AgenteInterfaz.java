package sma;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.List;
import java.util.Scanner;

public class AgenteInterfaz extends Agent {

    public static final String NOMBRE = "decisor";
    public static final String AGENTE_SLR = "slr";
    public static final String AGENTE_MONTECARLO = "montecarlo";

    private static final long TIMEOUT_MS = 20_000;

    private enum Enfoque { PREDICTIVO, ESTOCASTICO, DESCONOCIDO }

    private static final class Diagnostico {
        final Enfoque enfoque;
        final String motivo;
        Diagnostico(Enfoque enfoque, String motivo) {
            this.enfoque = enfoque;
            this.motivo = motivo;
        }
    }

    private final Scanner consola = new Scanner(System.in);

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Agente Interfaz listo.");
        addBehaviour(new CicloUsuario());
    }

    @Override
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Finalizando plataforma");
        // Se apaga el contenedor desde otro hilo para no bloquear al agente
        new Thread(() -> {
            try {
                getContainerController().kill();
            } catch (Exception ignorada) {
                // nada que hacer
            }
            System.exit(0);
        }).start();
    }


    private class CicloUsuario extends CyclicBehaviour {

        private int contador = 0;

        @Override
        public void action() {
            System.out.println("Para usar el predictivo nomas poner la coordenada, para el estocastico se tiene que poner la siguiente forma\n " +
                    "p_max = int\n" +
                    "duracion = int\n" +
                    "n_puntos = int\n" +
                    "semilla = int");

            StringBuilder captura = new StringBuilder();
            while (true) {
                if (!consola.hasNextLine()) { myAgent.doDelete(); return; }
                String linea = consola.nextLine();

                if (captura.length() == 0 && linea.trim().equalsIgnoreCase("salir")) {
                    myAgent.doDelete();
                    return;
                }
                if (linea.trim().isEmpty()) {
                    if (captura.length() > 0) break;
                    continue;
                }
                captura.append(linea).append('\n');
            }
            String datos = captura.toString();

            Diagnostico d = analizarEstructura(datos);
            System.out.println("  > Análisis estructural: " + d.motivo);

            if (d.enfoque == Enfoque.DESCONOCIDO) {
                System.out.println("No hay agente para este dataset");
                return;
            }

            // 2) Enrutamiento punto a punto (REQUEST)
            String destino = (d.enfoque == Enfoque.PREDICTIVO) ? AGENTE_SLR : AGENTE_MONTECARLO;
            String convId = "sim-" + (++contador) + "-" + System.currentTimeMillis();

            ACLMessage req = new ACLMessage(ACLMessage.REQUEST);
            req.addReceiver(new AID(destino, AID.ISLOCALNAME));
            req.setConversationId(convId);
            req.setOntology("analisis-datos");
            req.setContent(datos);               // datos tal cual los dio el usuario
            myAgent.send(req);
            System.out.println("  > REQUEST enviado a '" + destino + "'. Esperando respuesta...");

            // 3) Espera de la respuesta (INFORM / FAILURE) de esa conversación
            ACLMessage resp = myAgent.blockingReceive(
                    MessageTemplate.MatchConversationId(convId), TIMEOUT_MS);

            if (resp == null) {
                System.out.println( destino + "' no respondió.");
            } else if (resp.getPerformative() == ACLMessage.INFORM) {
                System.out.println("\n Resultado = " + resp.getSender().getLocalName());
                System.out.println(resp.getContent());
            } else {
                System.out.println("  El agente tiene un problema: " + resp.getContent());
            }
        }
    }

    private static final String NUM = "[-+]?\\d+(\\.\\d+)?([eE][-+]?\\d+)?";

    private Diagnostico analizarEstructura(String contenido) {
        List<String> lineas = contenido.lines()
                .map(String::trim)
                .filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .toList();

        if (lineas.isEmpty()) {
            return new Diagnostico(Enfoque.DESCONOCIDO, "está vacío.");
        }

        boolean claveValor = lineas.stream()
                .allMatch(l -> l.matches("^[A-Za-z_][A-Za-z0-9_]*\\s*=\\s*\\S.*$"));
        if (claveValor) {
            return new Diagnostico(Enfoque.ESTOCASTICO,
                    "dataset paramétrico (" + lineas.size() + " parámetros clave=valor, sin serie "
                    + "histórica) -> escenario con incertidumbre -> Agente Estocástico (Monte Carlo).");
        }

        for (String sep : new String[] { ",", ";", "\t" }) {
            int cols = lineas.get(0).split(sep, -1).length;
            if (cols < 2) continue;
            final String s = sep;
            boolean mismaAnchura = lineas.stream().allMatch(l -> l.split(s, -1).length == cols);
            if (!mismaAnchura) continue;

            int desde = esFilaNumerica(lineas.get(0), sep) ? 0 : 1;
            List<String> filas = lineas.subList(desde, lineas.size());
            boolean todoNumerico = !filas.isEmpty()
                    && filas.stream().allMatch(l -> esFilaNumerica(l, s));
            if (!todoNumerico) continue;

            if (cols == 2 && filas.size() >= 3) {
                return new Diagnostico(Enfoque.PREDICTIVO,
                        "tabla histórica de " + filas.size() + " filas x 2 columnas numéricas "
                        + "(variable independiente, dependiente) -> Agente de Análisis Predictivo.");
            }
            return new Diagnostico(Enfoque.DESCONOCIDO,
                    "tabla numérica de " + filas.size() + " filas x " + cols + " columnas: "
                    + "se necesitan 3 coordenadas minimo");
        }

        return new Diagnostico(Enfoque.DESCONOCIDO,
                "No se ingresaron las coordenadas ni datos clave valor");
    }

    private static boolean esFilaNumerica(String linea, String sep) {
        for (String campo : linea.split(sep, -1)) {
            if (!campo.trim().matches(NUM)) return false;
        }
        return true;
    }
}
