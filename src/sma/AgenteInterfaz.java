package sma;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.List;
import java.util.Scanner;

/**
 * AGENTE 1: INTERFAZ / DECISOR.
 *
 * - Punto de entrada del usuario: los datos se escriben/pegan directamente en la consola.
 * - Analiza SOLO LA ESTRUCTURA del dataset (formato, columnas, tipo de campos).
 *   NO calcula nada: ni regresiones ni simulaciones.
 * - Deduce a qué especialista enviar los datos y los enruta SIN modificarlos.
 * - Muestra por pantalla el resultado que le devuelve el especialista.
 *
 * Comunicación punto a punto: AID por nombre local, sin Directory Facilitator.
 */
public class AgenteInterfaz extends Agent {

    public static final String NOMBRE = "decisor";
    public static final String AGENTE_SLR = "slr";
    public static final String AGENTE_MONTECARLO = "montecarlo";

    private static final long TIMEOUT_MS = 20_000;

    private enum Enfoque { PREDICTIVO, ESTOCASTICO, DESCONOCIDO }

    /** Resultado del análisis estructural: a quién enviar y por qué. */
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
        System.out.println("[" + getLocalName() + "] Agente Interfaz/Decisor listo.");
        addBehaviour(new CicloUsuario());
    }

    @Override
    protected void takeDown() {
        System.out.println("[" + getLocalName() + "] Finalizando plataforma...");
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

    // ------------------------------------------------------------------
    // Ciclo de interacción con el usuario
    // ------------------------------------------------------------------
    private class CicloUsuario extends CyclicBehaviour {

        private int contador = 0;

        @Override
        public void action() {
            System.out.println("\n--------------------------------------------------------");
            System.out.println("Escribe o pega los datos (una línea por fila/parámetro).");
            System.out.println("Para terminar la captura, deja una línea vacía y pulsa Enter.");
            System.out.println("Escribe 'salir' (solo) para cerrar el programa.");
            System.out.println("--------------------------------------------------------");

            StringBuilder captura = new StringBuilder();
            while (true) {
                if (!consola.hasNextLine()) { myAgent.doDelete(); return; }
                String linea = consola.nextLine();

                if (captura.length() == 0 && linea.trim().equalsIgnoreCase("salir")) {
                    myAgent.doDelete();
                    return;
                }
                if (linea.trim().isEmpty()) {
                    if (captura.length() > 0) break;   // fin de captura
                    continue;                          // ignora vacías iniciales
                }
                captura.append(linea).append('\n');
            }
            String datos = captura.toString();

            // 1) Análisis estructural (sin cálculos)
            Diagnostico d = analizarEstructura(datos);
            System.out.println("  > Análisis estructural: " + d.motivo);

            if (d.enfoque == Enfoque.DESCONOCIDO) {
                System.out.println("  ! No hay agente especialista adecuado para este dataset.");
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
                System.out.println("  ! Tiempo de espera agotado: '" + destino + "' no respondió.");
            } else if (resp.getPerformative() == ACLMessage.INFORM) {
                System.out.println("\n===== RESULTADO (" + resp.getSender().getLocalName() + ") =====");
                System.out.println(resp.getContent());
                System.out.println("=======================================");
            } else {
                System.out.println("  ! El especialista reportó un problema: " + resp.getContent());
            }
        }
    }

    // ------------------------------------------------------------------
    // Análisis estructural: solo inspecciona forma, nunca calcula
    // ------------------------------------------------------------------
    private static final String NUM = "[-+]?\\d+(\\.\\d+)?([eE][-+]?\\d+)?";

    private Diagnostico analizarEstructura(String contenido) {
        List<String> lineas = contenido.lines()
                .map(String::trim)
                .filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .toList();

        if (lineas.isEmpty()) {
            return new Diagnostico(Enfoque.DESCONOCIDO, "el archivo está vacío.");
        }

        // Caso A: todas las líneas son "clave = valor" -> escenario paramétrico
        boolean claveValor = lineas.stream()
                .allMatch(l -> l.matches("^[A-Za-z_][A-Za-z0-9_]*\\s*=\\s*\\S.*$"));
        if (claveValor) {
            return new Diagnostico(Enfoque.ESTOCASTICO,
                    "dataset paramétrico (" + lineas.size() + " parámetros clave=valor, sin serie "
                    + "histórica) -> escenario con incertidumbre -> Agente Estocástico (Monte Carlo).");
        }

        // Caso B: tabla delimitada con columnas numéricas -> serie histórica
        for (String sep : new String[] { ",", ";", "\t" }) {
            int cols = lineas.get(0).split(sep, -1).length;
            if (cols < 2) continue;
            final String s = sep;
            boolean mismaAnchura = lineas.stream().allMatch(l -> l.split(s, -1).length == cols);
            if (!mismaAnchura) continue;

            // La primera fila puede ser encabezado (no numérica)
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
                    + "se requieren exactamente 2 columnas y al menos 3 filas.");
        }

        return new Diagnostico(Enfoque.DESCONOCIDO,
                "estructura no reconocida (ni clave=valor ni tabla numérica delimitada).");
    }

    private static boolean esFilaNumerica(String linea, String sep) {
        for (String campo : linea.split(sep, -1)) {
            if (!campo.trim().matches(NUM)) return false;
        }
        return true;
    }
}
