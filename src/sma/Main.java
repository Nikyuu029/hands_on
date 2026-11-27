package sma;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;          // ojo: shadowing intencional de java.lang.Runtime
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;


public class Main {

    public static void main(String[] args) throws Exception {
        Runtime rt = Runtime.instance();
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.MAIN_HOST, "localhost");
        perfil.setParameter(Profile.GUI, "false");

        ContainerController contenedor = rt.createMainContainer(perfil);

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
