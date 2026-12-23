package parking.commun;

import java.rmi.*;
import java.util.List;
import parking.commun.Donnees.*;

public interface ServiceParking extends Remote {
    String NOM = "Parkings";

    Session connecter(String nom, String motDePasse) throws RemoteException, Refus;
    void deconnecter(String jeton) throws RemoteException;
    Tableau consulter(String jeton) throws RemoteException, Refus;
    List<Evenement> historique(String jeton) throws RemoteException, Refus;
    void agir(String jeton, Action action, String site, int place, long reference)
            throws RemoteException, Refus;
    void reglerSeuil(String jeton, int seuil) throws RemoteException, Refus;
}
