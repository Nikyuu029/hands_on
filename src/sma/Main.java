package sma;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;          // ojo: shadowing intencional de java.lang.Runtime
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

/**
 * Arranca la plataforma JADE y crea los 3 agentes.
 * No se usa Directory Facilitator: los agentes se conocen por su nombre local.
 */
public class Main {

    public static void main(String[] args) throws Exception {
        Runtime rt = Runtime.instance();
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.MAIN_HOST, "localhost");
        perfil.setParameter(Profile.GUI, "false");

        ContainerController contenedor = rt.createMainContainer(perfil);

        // Primero los especialistas, al final la interfaz (que pide datos al usuario)
        AgentController predictivo = contenedor.createNewAgent(
                AgenteInterfaz.AGENTE_SLR, AgenteSLR.class.getName(), null);
        AgentController estocastico = contenedor.createNewAgent(
                AgenteInterfaz.AGENTE_MONTECARLO, AgenteMonteCarlo.class.getName(), null);
        AgentController decisor = contenedor.createNewAgent(
                AgenteInterfaz.NOMBRE, AgenteInterfaz.class.getName(), null);

        predictivo.start();
        estocastico.start();
        decisor.start();
    }
}
