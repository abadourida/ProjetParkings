"""Régénération facultative des deux PDF avec Python 3, Pycairo et les polices Lato/DejaVu."""
import cairo as ca
import math
import os
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
N='132646'; B='2754C5'; G='007660'; O='9B5400'; T='364A66'; D='5B6D84'
M='65E3C5'; F='F1F5FB'; W='FFFFFF'; E='DAF6EE'; L='D6E0EC'; S='FFF0D6'
def ouvrir(nom,w,h):
    global pdf,c
    pdf=ca.PDFSurface('../'+nom+'.pdf',w,h)
    pdf.set_metadata(ca.PDF_METADATA_TITLE,nom.replace('_',' '))
    c=ca.Context(pdf)
def couleur(col):
    c.set_source_rgb(*(int(col[i:i+2],16)/255 for i in (0,2,4)))
def rect(x,y,w,h,f=W,bord=None):
    c.rectangle(x,y,w,h)
    couleur(f)
    c.fill_preserve()
    if bord:
        couleur(bord); c.set_line_width(.8); c.stroke()
    c.new_path()
def police(s,gras=False,mono=False):
    c.select_font_face('DejaVu Sans Mono' if mono else 'Lato',ca.FONT_SLANT_NORMAL,
                       ca.FONT_WEIGHT_BOLD if gras else ca.FONT_WEIGHT_NORMAL)
    c.set_font_size(s)
def largeur(v):return c.text_extents(v).x_advance
def txt(x,y,v,s=11,col=T,gras=False,a='g',mono=False,lim=None):
    police(s,gras,mono)
    n=largeur(v)
    if lim and n>lim:
        s=s*lim/n;police(s,gras,mono);n=largeur(v)
    if a=='c':x-=n/2
    if a=='d':x-=n
    couleur(col);c.move_to(x,y);c.show_text(v)
def milieu(x,y,v,s=11,col=N,gras=True,lim=None):txt(x,y,v,s,col,gras,'c',lim=lim)
def texte(x,y,v,w=507,s=12,col=T,inter=1.43,gras=False):
    police(s,gras)
    ligne=''
    for mot in v.split():
        if largeur(ligne+' '+mot)>w and ligne:
            txt(x,y,ligne,s,col,gras)
            ligne='';y+=s*inter
        ligne=(ligne+' '+mot).strip()
    txt(x,y,ligne,s,col,gras)
    return y+s*inter
def trait(x,y,z,t,col=L,ep=1,point=False):
    c.set_line_width(ep);couleur(col)
    if point:c.set_dash([4,3])
    c.move_to(x,y);c.line_to(z,t);c.stroke();c.set_dash([])
def fleche(x,y,z,t,col=B,point=False,uml=False):
    trait(x,y,z,t,col,1.3,point)
    ang=math.atan2(t-y,z-x)
    c.move_to(z,t)
    for a in [ang+.47,ang-.47]:c.line_to(z-8*math.cos(a),t-8*math.sin(a))
    c.close_path();couleur(W if uml else col);c.fill_preserve();couleur(col);c.stroke()
def boite(x,y,w,h,titre,ss='',fond=F,col=N):
    rect(x,y,w,h,fond)
    milieu(x+w/2,y+h/2+(-4 if ss else 4),titre,12,col,True,w-8)
    if ss:milieu(x+w/2,y+h/2+13,ss,10,col,False,w-8)
def image(n,x,y,w,r=1):
    im=ca.ImageSurface.create_from_png('vue%d.png'%n)
    h=im.get_height()*w/im.get_width()*r
    rect(x-1,y-1,w+2,h+2,W,L)
    c.save();c.rectangle(x,y,w,h);c.clip();c.translate(x,y);c.scale(w/im.get_width(),w/im.get_width())
    c.set_source_surface(im);c.paint();c.restore()
    return y+h
def motif(x,y,f):
    c.save();c.translate(x,y);c.scale(f,f)
    for i,ligne in enumerate(['XLXXLL','XLRLLX','LLXLLL','XXLXLX']):
        for j,ch in enumerate(ligne):
            a,b=j*51,i*60
            teinte={'X':'39547E','L':M,'R':'FFC476'}[ch]
            rect(a,b,42,50,teinte)
            milieu(a+21,b+30,'%02d'%(6*i+j+1),12,N if ch!='X' else W)
    c.restore()
def arch():
    for i in range(3):
        boite(0,8+i*68,116,52,'Agent P0'+str(i+1),['24 places','20 places','32 places'][i],E,G)
    boite(210,8,133,188,'Serveur central','GestionParkings',N,W)
    milieu(276,42,'Sockets Java',10,M)
    milieu(276,167,'Moniteur partagé',10,M)
    boite(414,68,93,68,'Client','Swing MVC',F,B)
    fleche(117,68,209,68);milieu(163,58,'UDP 5100',10,B)
    fleche(117,136,209,136,G);fleche(209,144,117,144,G);milieu(163,125,'TCP 5101',10,G)
    fleche(344,99,413,99);fleche(413,107,344,107)
    milieu(378,89,'RMI',10,B);milieu(378,122,'5102',10,B)
    boite(210,232,133,52,'Journal TSV','disque local',S,O)
    fleche(276,197,276,231,O)
    boite(414,198,93,50,'Registre','1099',F,B)
    fleche(461,136,461,197,B,True)
    milieu(479,170,'stub',9,D)
def sequence(noms,messages):
    pas=397/(len(noms)-1)
    for i,nom in enumerate(noms):
        x=55+i*pas
        boite(x-55,0,110,34,nom,'',N,W)
        trait(x,34,x,len(messages)*35+54,D,1,True)
    for i,(a,b,libelle) in enumerate(messages):
        x,z=55+a*pas,55+b*pas
        y=66+35*i
        col=G if a>b else B
        fleche(x,y,z,y,col,a>b)
        milieu((x+z)/2,y-7,libelle,10,col,True,abs(z-x)-8)
def dessiner(x,y,f,fonction,*args):
    c.save();c.translate(x,y);c.scale(f,f);fonction(*args);c.restore()
def page(no,section,titre,chapo):
    global num,y
    num=no
    rect(0,0,595,842)
    rect(0,0,595,6,N)
    rect(44,33,20,20,N);milieu(54,48,'P',14,M)
    txt(74,48,'PARC    /    GESTION INTELLIGENTE DES PARKINGS',9,N,True)
    txt(551,48,section.upper(),9,G,True,'d')
    trait(44,68,551,68)
    txt(44,111,titre,27,N,True,lim=507)
    y=texte(44,139,chapo,507,13.5,B,1.35)+20
    trait(44,793,551,793)
    txt(44,813,'Multi-threading et programmation réseaux     /     2026–2027',9,D)
    txt(551,813,'%02d   /   18'%no,10,N,True,'d')
def fin():
    if y>790:print('Dépassement page',num,y)
    c.show_page()
def bloc(t,v):
    global y
    txt(44,y,t,15,N,True)
    y=texte(44,y+22,v)+18
def note(t,v):
    global y
    ligne=y
    police(11.5)
    mots=v.split()
    h=1;phrase=''
    for m in mots:
        if largeur(phrase+' '+m)>463 and phrase:h+=1;phrase=''
        phrase=(phrase+' '+m).strip()
    haut=44+h*16.5
    rect(44,y-10,507,haut,E);rect(44,y-10,3,haut,G)
    txt(60,y+10,t,12,G,True);texte(60,y+30,v,463,11.5,N)
    y=ligne+haut+5
def code(*lignes):
    global y
    rect(44,y-8,507,len(lignes)*18+22,N)
    for ligne in lignes:
        txt(57,y+13,ligne,10.1,M,False,mono=True,lim=478);y+=18
    y+=38
def tableau(entetes,lignes,tailles):
    global y
    y-=8
    for i,ligne in enumerate([entetes]+lignes):
        h=29 if i==0 else 34
        rect(44,y,507,h,N if not i else F if i%2 else W)
        x=44
        for v,w in zip(ligne,tailles):
            txt(x+8,y+h/2+4,v,10.8,W if not i else N if x==44 else T,i==0 or x==44,lim=w-14)
            x+=w
        y+=h
    trait(44,y,551,y);y+=31
def figure(f,h,*args):
    global y
    dessiner(44,y,1,f,*args);y+=h+32
def acteurs():
    rect(118,0,389,295,W,L)
    txt(133,19,'Système de gestion des parkings',11,N,True)
    for n,(lib,xpos,ypos) in enumerate([('Utilisateur',47,59),('Administrateur',47,173),('Agent Java',47,248)]):
        x=xpos;d=ypos
        c.new_path();c.arc(x,d-19,7,0,math.tau);couleur(N);c.set_line_width(1.5);c.stroke()
        for pts in [(x,d-12,x,d+7),(x-14,d-6,x+14,d-6),(x,d+7,x-10,d+20),(x,d+7,x+10,d+20)]:
            trait(*pts,N,1.5)
        milieu(x,d+35,lib,10,N)
    fleche(47,144,47,98,N,False,True)
    for i,nom in enumerate(['Se connecter','Rechercher et filtrer les parkings',
            'Gérer ses propres réservations','Consulter et exporter l’historique',
            'Administrer les places et réservations','Régler le seuil d’alerte',
            'Émettre un état ou un événement']):
        z=44+36*i
        trait(64,57 if i<4 else 173 if i<6 else 248,200,z,D)
        c.save();c.translate(332,z);c.scale(132,15);c.new_path();c.arc(0,0,1,0,math.tau);c.restore()
        couleur(E if i==6 else F);c.fill_preserve();couleur(G if i==6 else B);c.stroke()
        milieu(332,z+4,nom,10.5,N)
def classes():
    def classe(x,d,titre,atts,ops):
        rect(x,d,149,109,W,L);rect(x,d,149,27,N)
        milieu(x+74,d+17,titre,10.5,W)
        for i,v in enumerate(atts):txt(x+7,d+42+13*i,v,9.3,T)
        trait(x,d+65,x+149,d+65)
        for i,v in enumerate(ops):txt(x+7,d+82+13*i,v,9.3,G)
    classe(0,0,'Client',['− vue : Vue','− session : Session'],['+ agir(…)','− actualiser()'])
    classe(179,0,'«interface» ServiceParking',[],['+ consulter(jeton) : Tableau','+ agir(…), + reglerSeuil(…)'])
    classe(358,0,'Tableau',['+ seuil : int','+ parkings : List<Parking>'],['+ reservations()','+ evenements()'])
    classe(0,165,'Serveur',['− udp : DatagramSocket','− tcp : ServerSocket'],['+ demarrer()','− servir(socket)'])
    classe(179,165,'GestionParkings',['− parcs : Map','− reservations : Map'],['+ recevoir(Etat) : boolean','+ traiter(Signal) : Reponse'])
    classe(358,165,'Journal',['− fichier : Path','− lignes : List<Evenement>'],['~ ajouter(Evenement)','~ lignes() : List'])
    fleche(149,53,178,53,B,True);fleche(328,53,357,53,B,True)
    fleche(253,165,253,110,B,True,True)
    txt(263,141,'réalise',10,B)
    fleche(149,215,178,215);fleche(328,215,357,215)
    milieu(164,205,'1',9);milieu(343,205,'1',9)
def cycle():
    boite(0,55,103,52,'Libre','L',E,G);boite(199,55,107,52,'Réservée','R',S,O)
    boite(402,55,105,52,'En cours','C',F,B)
    fleche(104,68,198,68);milieu(151,58,'Réserver',10,B)
    fleche(198,97,104,97,G);milieu(151,113,'Annuler',10,G)
    fleche(307,80,401,80);milieu(354,70,'Entrée',10,B)
    trait(454,54,454,15,G);trait(454,15,51,15,G);fleche(51,15,51,54,G)
    milieu(252,9,'Libérer et clôturer la réservation',10,G)
    boite(0,179,103,49,'Occupée','X',F,B)
    fleche(36,108,36,178);fleche(67,178,67,108,G)
    txt(0,148,'Entrée',9,B);txt(76,148,'Sortie',9,G)
    txt(150,177,'Deux origines de l’occupation',13,N,True)
    texte(150,198,'Un véhicule simulé quitte une place X. Une place C reste sous le contrôle du titulaire ou de l’administrateur.',345,11)
ouvrir('Rapport_technique',595,842)
rect(0,0,595,842,N)
rect(44,48,37,37,M);milieu(62,75,'P',24,N)
txt(96,72,'PARC    /    RAPPORT TECHNIQUE',11,W,True)
txt(44,162,'Gestion intelligente',44,W,True)
txt(44,212,'de parkings',44,M,True)
texte(45,260,'Architecture distribuée en Java, simulation de capteurs et réservation concurrente de places.',460,18,W)
motif(45,355,1.38)
txt(45,753,'MULTI-THREADING ET PROGRAMMATION RÉSEAUX',11,M,True)
txt(45,781,'Année universitaire 2026–2027',14,W)
c.show_page()
page(2,'Cadrage','Le problème à résoudre','Comment garder une place disponible pour son titulaire si un autre client ou un capteur demande la même place au même instant ?')
bloc('Un cas concret','À Casa Voyageurs, deux clients voient la place 4 en vert. Entre la consultation et le clic, le capteur peut lui aussi simuler une entrée. Le serveur doit prendre une seule décision et rendre ce résultat observable par tous les participants.')
bloc('Objectifs vérifiables','Le client recherche un parking, consulte les places et suit sa réservation jusqu’à la sortie. Le gestionnaire surveille la capacité, les alertes et les interruptions. Une opération acceptée laisse une trace datée que le serveur peut relire après un redémarrage.')
tableau(['Partie','Questions traitées','Pages'],[
('Architecture','Acteurs, processus et classes','03–05'),('Domaine','États et règles de calcul','06'),
('Réseau','Datagrammes, événements et appels distants','07–09'),('Concurrence','Threads, conflits et indisponibilités','10–12'),
('Données et interface','Journal, contrôleur et écrans Swing','13–16'),('Validation','Tests, lancement et limites','17–18')],[130,315,62])
note('Périmètre de la maquette','Les trois sites configurés représentent 76 places simulées. La réservation est immédiate et reste valable jusqu’à une action explicite. Aucun équipement physique, paiement ou créneau horaire n’est nécessaire.')
fin()
page(3,'UML  /  Cas d’utilisation','Qui peut agir sur le système ?','Les deux profils se connectent par le client Swing. Un agent s’identifie séparément par son site et son instance de simulation.')
dessiner(69,y,.9,acteurs);y+=296
bloc('Utilisateur et administrateur','L’utilisateur consulte les disponibilités, réserve une place libre, annule sa réservation ou confirme son entrée puis sa sortie. Il consulte les événements publics et ses propres opérations. L’administrateur hérite de ces droits, supervise toutes les réservations, règle le seuil et peut libérer une place de capteur.')
bloc('Agent logiciel','Un agent annonce son état initial et envoie des relevés périodiques. Il propose les entrées et sorties simulées, puis applique la décision du serveur. Une panne simulée suspend les messages des deux canaux.')
note('Vérification côté serveur','Le rôle est associé au jeton lors de la connexion. Même si un client appelle directement une méthode RMI, le serveur revérifie les droits sur la réservation visée.')
fin()
page(4,'Architecture','Trois composants distribués','Les trois agents, le serveur et le client de démonstration s’exécutent dans cinq machines virtuelles Java distinctes.')
figure(arch,284)
bloc('Une responsabilité par composant','Chaque agent connaît sa capacité et simule ses véhicules. Le serveur conserve la version de référence de chaque site, arbitre les écritures et publie son interface distante. Swing affiche des copies sérialisées. L’interface ne lit jamais le fichier du serveur.')
bloc('Démarrage','Demo initialise le serveur et le registre dans la même JVM. Après publication du service Parkings, ProcessBuilder lance une JVM par identifiant configuré et une JVM pour le client. On peut aussi démarrer ces processus depuis des terminaux séparés.')
note('Lecture du schéma','Le registre sur 1099 sert à obtenir le représentant distant, ou stub. Les appels métier passent ensuite par le port 5102. Les ports 5100 et 5101 sont réservés aux agents.')
fin()
page(5,'UML  /  Classes','Le contrat et ses implémentations','Vue partielle des classes de production. Les noms correspondent aux sources des paquets parking.client, parking.commun et parking.serveur.')
figure(classes,274)
bloc('Contrat commun','ServiceParking étend Remote. GestionParkings implémente ce contrat et reçoit aussi les messages des sockets. Serveur exporte l’objet via UnicastRemoteObject. Le client ne conserve qu’une référence au service distant et les valeurs nécessaires à son affichage.')
bloc('Objets échangés','Les records Session, Parking, Reservation, Evenement et Tableau sont sérialisables. Les collections renvoyées sont des copies non modifiables. La structure interne Parc conserve le plan mutable, la version, l’instance et le dernier contact.')
bloc('Partie agent','Agent possède un objet Capteurs et une file de Signal. Les records Etat, Signal et Reponse de Protocole centralisent l’encodage et le décodage pour que les deux extrémités utilisent les mêmes champs.')
fin()
page(6,'Domaine','Le cycle de vie d’une place','Une place appartient à un seul état. La réservation bloque l’accès à cette place sans augmenter le nombre de véhicules présents.')
dessiner(72,y,.88,cycle);y+=232
bloc('Calcul de la disponibilité','Pour un site actif, chaque caractère du plan correspond à une place numérotée à partir de 1. On compte L pour les disponibilités et R pour les réservations. Les véhicules présents occupent les places X ou C.')
code('total = libres + réservées + occupées','occupation (%) = 100 × (X + C) / total')
bloc('Exemple de lecture','Si 12 véhicules sont garés et une place réservée sur un site de 24 places, il reste 11 places disponibles. Le taux d’occupation est de 50 %. Un parking peut donc être complet au sens de la disponibilité sans atteindre 100 % d’occupation.')
note('Durée de vie de la référence','Une annulation conserve le statut ANNULEE dans l’historique. Une sortie après confirmation produit TERMINEE. Une autre réservation de la même place reçoit une nouvelle référence.')
fin()
page(7,'Réseau  /  UDP','Un état par datagramme','Chaque seconde, l’agent transmet son plan complet au port 5100. Le serveur identifie le site, mesure sa présence et contrôle la cohérence des compteurs.')
bloc('Structure de la trame','L’agent construit un Etat et l’encode en UTF-8, avec une barre verticale comme séparateur. Un UUID distingue deux lancements du même agent. La trame illustrative ci-dessous représente quatre places, dont deux libres.')
code('P01|45c9752d-f67f-4778-a7ba-f80ada923404|9|1797555600000|3|4|2|LXRL')
tableau(['Champs','Usage à la réception'],[
('Site et UUID','Identifier le parking et son processus actif.'),
('Numéro','Rejeter une répétition ou un datagramme arrivé en retard.'),
('Date en millisecondes','Conserver le repère temporel émis par l’agent dans la trame.'),
('Version','Repérer un plan différent à version identique.'),
('Total et disponibilités','Vérifier la longueur du plan et le nombre de L.'),
('Plan','Lire les codes L, X, R ou C, pour 1 à 500 places.')],[161,346])
bloc('Du premier envoi au suivi courant','Pour un site neuf, le premier relevé initialise l’occupation. Le serveur neutralise tout code R ou C reçu à cette étape. Une fois ce plan connu, seuls les mouvements TCP validés et les commandes RMI changent les places. Les relevés UDP suivants confirment la présence et révèlent les divergences.')
note('Perte d’un datagramme','Il suffit d’attendre le relevé suivant. Le serveur utilise sa propre horloge pour éviter les décalages entre agents.')
fin()
page(8,'Réseau  /  TCP','Valider les mouvements','Le serveur écoute sur le port 5101. Une connexion courte transporte une proposition de mouvement et sa réponse, chacune sur une ligne UTF-8.')
bloc('Du capteur à la validation','Capteurs choisit une entrée sur une place L ou une sortie sur une place X. Les caractères R et C sont exclus. Le thread TCP retire la proposition de la file et l’envoie avec l’identifiant du site, l’UUID, la version du plan, le type et le numéro de place.')
code('P01|45c9752d-f67f-4778-a7ba-f80ada923404|3|ENTREE|1','OK|4|XXRL')
tableau(['Signal','Interprétation'],[
('ENTREE / SORTIE','Mouvement ordinaire sur une place du plan.'),
('COMPLET','Entrée sollicitée sur la dernière place libre.'),
('REOUVERTURE','Sortie sollicitée alors que le parking est complet.'),
('ANOMALIE','Défaut de capteur simulé, journalisé sans déplacer de véhicule.'),
('SYNCHRO','Récupération du plan initial ou attente si tout est réservé.')],[145,362])
bloc('Conflit avec une réservation','Si le client a déjà réservé la place 1, la version du site a changé. Le serveur refuse le mouvement et renvoie le plan courant, par exemple SYNC|4|RXRL. L’agent remplace sa copie sous verrou puis prépare un nouveau mouvement au cycle suivant.')
note('Coupure avant la réponse','Un événement appliqué par le serveur peut avoir perdu son accusé. La version de l’agent reste alors en retard. Le prochain échange le resynchronise, sans réappliquer le mouvement précédent.')
fin()
page(9,'Réseau  /  Java RMI','Les services accessibles à Swing','Le client résout le nom Parkings dans le registre intégré au serveur. Il appelle ensuite les méthodes de ServiceParking depuis un thread dédié.')
code('Registry registre = LocateRegistry.getRegistry(config.hote, config.registre);',
     'ServiceParking service = (ServiceParking) registre.lookup(ServiceParking.NOM);',
     'Session s = service.connecter(nom, mot);','Tableau tableau = service.consulter(s.jeton());')
tableau(['Méthode','Effet et résultat'],[
('connecter','Vérifie le compte et remet un jeton opaque associé au rôle.'),
('consulter','Renvoie sites, réservations visibles, seuil et événements récents.'),
('agir','Vérifie le jeton, le site, la place, la référence et l’action demandée.'),
('reglerSeuil','Autorise un administrateur à fixer un seuil entre 1 et 100.'),
('historique','Renvoie tous les événements visibles pour l’export CSV.'),
('deconnecter','Supprime la session correspondant au jeton.')],[125,382])
bloc('Erreurs métier et indisponibilité','Un refus, par exemple une place déjà prise, remonte comme une exception Refus avec un message lisible. Une panne de transport déclenche un avertissement. Lors des consultations suivantes, le client recherche à nouveau le service. Si le serveur a redémarré, les sessions en mémoire ont disparu et il faut se reconnecter.')
note('Pourquoi séparer la consultation et l’export ?','La vue actualisée toutes les 1,5 seconde limite sa liste à 200 événements. La méthode historique ne transfère la totalité des événements visibles que lorsque le client demande un fichier.')
fin()
page(10,'Concurrence','Répartir le travail entre threads','Les attentes réseau, la simulation et le dessin Swing ont des rythmes différents. Les répartir évite de suspendre l’interface pendant une lecture de socket.')
tableau(['Composant','Tâche ou mécanisme','Responsabilité'],[
('Agent','Planificateur de simulation','Choisir un mouvement toutes les 3,5 s.'),
('Agent','Planificateur UDP','Envoyer le plan chaque seconde.'),
('Agent','Thread TCP','Attendre la file, transmettre et lire la réponse.'),
('Serveur','Deux threads d’écoute','Recevoir les datagrammes et accepter les sockets.'),
('Serveur','Pool fixe de 8 threads','Traiter les connexions TCP concurrentes.'),
('Serveur','Planificateur de surveillance','Contrôler le délai au moins deux fois par seconde.'),
('Serveur','Threads du service RMI','Exécuter les requêtes des clients.'),
('Client','Exécuteur à un thread','Sérialiser les appels distants et l’écriture CSV.'),
('Client','Thread Swing (EDT)','Gérer les clics et appliquer les mises à jour.')],[80,172,255])
bloc('Entre la simulation et le réseau','Une ArrayBlockingQueue de capacité 1 relie le producteur et le consommateur. L’appel take attend une proposition. Si la file est déjà pleine, offer ignore le nouveau tirage. Aucun véhicule n’a encore changé d’état dans le modèle central à cette étape.')
bloc('Sections critiques','Capteurs protège la lecture et la mise à jour conjointes du plan et de sa version. GestionParkings verrouille les opérations de gestion sur sa propre instance. La lecture des sockets TCP se fait en dehors de ce moniteur, avec un délai de lecture de 2,5 secondes.')
fin()
msgs=[(0,1,'Réserver P01 / 4'),(2,1,'Réserver P01 / 4'),(1,3,'Journaliser RESERVATION'),(3,1,'Écriture terminée'),(1,0,'Succès, état R'),(1,2,'Refus, place indisponible')]
page(11,'UML  /  Séquence','Deux demandes pour une place','Sara et Amine consultent le même plan puis tentent une réservation. Le scénario ci-dessous illustre un ordre possible d’acquisition du verrou.')
figure(sequence,266,['Sara','GestionParkings','Amine','Journal'],msgs)
bloc('La décision est atomique','Le mot-clé synchronized protège la méthode agir. Le premier appel vérifie le code L, écrit l’événement et applique le passage à R avant de quitter la méthode. Le second appel peut alors lire le nouvel état et renvoyer un refus. Le nom du gagnant dépend de l’ordonnancement.')
bloc('Vérifier aussi les commandes tardives','Annuler, confirmer et libérer exigent une référence encore ouverte liée au site et à la place. Une ancienne commande ne peut donc pas clôturer la réservation suivante. Une annulation après confirmation de l’entrée est également refusée.')
note('Test de concurrence','Une CyclicBarrier libère 32 threads qui demandent la place 1 du même site. Le test compte les réponses et exige exactement un succès. Tout refus autre qu’une place indisponible fait échouer le test.')
fin()
page(12,'UML  /  Séquence','Perte et retour d’un agent','La surveillance suit le dernier message accepté, UDP ou TCP. La pause de démonstration suspend les deux canaux du site P03 pendant 18 secondes.')
figure(sequence,271,['Agent P03','Serveur','Surveillance','Client'],[
(0,1,'UDP n° 20'),(2,1,'Silence depuis 7 s'),(3,1,'consulter(jeton)'),(1,3,'P03 hors ligne'),(0,1,'UDP n° 21'),(1,3,'En ligne au prochain relevé')])
bloc('Détection et effets','Le plan reste mémorisé mais le tableau retire les capacités du site des indicateurs en service. Le client affiche un avertissement et masque les places du site. Une nouvelle réservation, une entrée ou une libération est refusée. L’annulation d’une réservation active reste possible dans l’onglet Réservations.')
bloc('Reprise du service','Un relevé plus récent fait repasser le parking en ligne. Une seconde instance ne peut remplacer une première instance encore active. Un agent relancé demande le plan central par TCP pour récupérer ses réservations et le dernier état connu.')
note('Chronologie attendue','Avec la configuration fournie, la pause commence à 20 s. Le site apparaît hors ligne vers 27 s, puis revient vers 38 s. L’actualisation de l’interface peut décaler ces observations.')
fin()
page(13,'Données','Journal des opérations et reprise','Les changements sont ajoutés à donnees/journal.tsv. Le journal conserve l’ordre des écritures et sert aussi à reconstruire le modèle au prochain lancement.')
bloc('Écrire avant de modifier le plan','La méthode noter crée un Evenement avec l’heure UTC du serveur. Journal.ajouter écrit une ligne à sept champs séparés par des tabulations. Une fois la ligne écrite, appliquer effectue le changement en mémoire. Le moniteur impose le même ordre pour les appels RMI et TCP.')
tableau(['Type','Effet lors de la relecture'],[
('INITIALISATION','Reconstitue le plan de départ et vérifie la capacité.'),
('ENTREE / SORTIE','Pose le code X ou L à la position indiquée.'),
('RESERVATION','Crée la référence, conserve le titulaire et pose R.'),
('ARRIVEE','Passe à EN_COURS et pose C.'),
('ANNULATION / LIBERATION','Clôture le dossier et remet la place à L.'),
('SEUIL','Restaure le dernier pourcentage configuré.'),
('ALERTE / INACTIF','Conserve une trace consultable sans réactiver un agent.')],[172,335])
bloc('Au redémarrage','Les sessions et l’état en ligne sont volontairement temporaires. Les identifiants et la capacité des parkings doivent rester compatibles avec le journal. Pour essayer une nouvelle configuration, arrêter le serveur et déplacer le journal dans un dossier de sauvegarde.')
note('Limite de la persistance','Le journal est chargé en mémoire. Une ligne incomplète peut empêcher le redémarrage. La maquette ne dispose ni de rotation automatique ni d’une transaction de base de données. Une seule instance du serveur doit écrire dans ce fichier.')
fin()
page(14,'Interface  /  MVC','Séparer l’affichage du réseau','Le client est une application Desktop Swing. Le contrôleur relie les composants graphiques au service Java RMI.')
boite(44,y,139,70,'Vue','Swing et actions',F,B)
boite(228,y,139,70,'Client','Contrôleur',N,W)
boite(412,y,139,70,'Modele','Filtre et sélection',E,G)
fleche(184,y+30,227,y+30);fleche(227,y+41,184,y+41,G)
fleche(368,y+30,411,y+30);fleche(411,y+41,368,y+41,G)
y+=108
bloc('Modèle de présentation','Modele conserve le dernier Tableau reçu, la session et la sélection. Le filtrage normalise les accents et la casse, puis applique la disponibilité demandée. La recherche concerne la liste des sites. Les indicateurs globaux continuent de décrire tous les sites en service.')
bloc('Vue et commandes','Connexion collecte les identifiants. Vue gère la navigation entre le tableau de bord, la liste des sites, le plan et les écrans de suivi. ActionsPlace propose les actions adaptées à la sélection. Le serveur contrôle les autorisations pour chaque commande.')
bloc('Actualisation sans attente graphique','Un Timer Swing demande périodiquement une consultation. Le contrôleur évite de lancer deux consultations simultanées. Le thread réseau récupère les données puis SwingUtilities.invokeLater les transmet à la vue. Le contrôleur écarte une réponse si la session a changé entre-temps.')
note('Exemple de panne','Si la consultation distante échoue, les chiffres restent visibles avec une mention de données figées. Toute écriture sans confirmation invite à vérifier l’historique avant de renouveler l’action.')
fin()
page(15,'Interface  /  Plan','Du tableau de bord au plan','Dans ParkSmart, une carte du tableau de bord ouvre le plan du site. L’écran ci-dessous montre la place A-04 du parking P-01 avec les données de test.')
y=image(0,44,y-7,507)+32
bloc('Trois sites, deux lectures','La page Statistiques recense 76 places en service, dont 37 libres, 38 occupées et une réservée. Sur P-02, 17 véhicules sur 20 places donnent un taux de 85 %. Le tableau de bord signale le dépassement du seuil de 80 %.')
bloc('Réserver depuis le plan','Dans Parkings, filtrer les sites et choisir Voir détail. Sélectionner une case verte et cliquer sur Réserver. Le contour bleu marque la sélection. Une fois la réservation validée, la case devient bleue. Une case rouge indique la présence d’un véhicule.')
fin()
page(16,'Interface  /  Suivi','Retrouver une opération','Le titulaire retrouve ses réservations et l’administrateur dispose de la liste complète. Les deux extraits proviennent du rendu hors écran de TestVue.')
def extrait(n,haut,bas):
    global y
    im=ca.ImageSurface.create_from_png('vue%d.png'%n)
    gauche=198
    echelle=507/(im.get_width()-gauche-8)
    c.save();c.rectangle(44,y,507,(bas-haut)*echelle);c.clip()
    c.translate(44,y);c.scale(echelle,echelle)
    c.set_source_surface(im,-gauche,-haut);c.paint();c.restore()
    y+=(bas-haut)*echelle+29
extrait(1,54,204)
bloc('Réservations','Sélectionner une ligne active pour annuler ou confirmer l’entrée. Une fois l’entrée confirmée, Libérer termine le stationnement. Les lignes clôturées conservent leur référence et leur statut, sans proposer de nouvelle action.')
extrait(2,54,294)
bloc('Historique et export','La table place les événements récents en tête. Le bouton Tout exporter en CSV interroge le serveur pour obtenir l’ensemble des lignes autorisées, puis propose un fichier local. Les champs sont entre guillemets, séparés par des points-virgules et encodés en UTF-8.')
note('Repères temporels','L’écran convertit les instants dans le fuseau du client. L’export conserve les dates UTC. Une référence lie la réservation, l’arrivée et la libération, même quand un administrateur intervient pour le titulaire.')
fin()
page(17,'Validation','Ce que mesurent les tests','Deux commandes séparent les vérifications reproductibles hors réseau du scénario d’intégration utilisant les sockets locales.')
code('./parking.sh test','./parking.sh test-reseau')
bloc('Résultats observés hors réseau','Tests a réussi sous JDK 21 avec une cible Java 17. Le scénario utilise le service en direct, une horloge contrôlée et un journal temporaire.')
tableau(['Vérification','Résultat observé'],[
('32 demandes simultanées','1 réservation acceptée et 31 refus pour indisponibilité.'),
('Conflit avec un capteur','La proposition obsolète reçoit le plan avec la place réservée.'),
('Alerte et activité','Seuil, saturation, réouverture, interruption et retour détectés.'),
('Droits et cycle de vie','Refus d’un tiers et d’une référence déjà clôturée.'),
('Relecture et CSV','Réservation et seuil restaurés, nombre de lignes CSV vérifié.'),
('Interface','Navigation, filtres, réservation et défilement vérifiés hors écran.')],[160,347])
bloc('Intégration à vérifier sur un poste local','TestReseau démarre un serveur temporaire, deux agents et un client RMI sans fenêtre. Il doit constater les états UDP, une anomalie TCP, une seule réservation sur douze tentatives puis la disparition et le retour du second site.')
note('État de la validation','La création d’une socket UDP a été refusée (« Operation not permitted »). Le réseau et les fenêtres interactives restent à vérifier sur un poste local.')
fin()
page(18,'Exploitation','Préparer la démonstration','Un JDK 17 ou plus récent, un bureau graphique et les ports locaux disponibles suffisent. Le guide README.md fournit les commandes par composant.')
code('cd ProjetParkings','./parking.sh demo pause')
bloc('Paramètres de départ','Le fichier config/parking.properties contient l’adresse annoncée, les ports, les périodes, le délai et les sites. L’occupation initiale est répartie au hasard lors de la première identification. Un journal existant conserve ensuite le dernier état validé.')
bloc('Ordre conseillé','Ouvrir la démonstration, se connecter et surveiller P03. Après le retour de l’agent, filtrer P01 et réserver une place. Confirmer l’entrée, libérer la place et retrouver sa référence dans le journal. Modifier le seuil et terminer par un export CSV.')
bloc('Cadre d’utilisation','Les mots de passe de démonstration sont lisibles dans la configuration du serveur. Les échanges ne sont pas chiffrés et l’UUID d’un agent distingue les processus sans prouver leur identité. L’application doit rester dans un environnement pédagogique isolé.')
bloc('Évolutions possibles','Un moniteur global simplifie la démonstration mais sérialise les opérations de sites distincts, y compris les écritures disque. À plus grande échelle, des transactions par place, un historique paginé et un stockage durable des comptes réduiraient ces limites.')
note('Supports associés','Le fichier Scenarios.md détaille les manipulations et les résultats attendus. La présentation PDF et le déroulé de Soutenance.md couvrent une démonstration de douze minutes.')
fin()
pdf.finish()

# Support 16:9 à projeter durant la démonstration
ouvrir('Presentation',960,540)
def slide(n,t,theme):
    rect(0,0,960,540)
    rect(0,0,960,7,N)
    rect(45,26,24,24,N)
    milieu(57,44,'P',17,M)
    txt(80,43,'PARC     /     '+theme.upper(),11,G,True)
    txt(915,44,'%02d   /   10'%n,12,D,True,'d')
    txt(44,98,t,33,N,True,lim=874)
def pied(v):
    rect(44,469,872,48,F)
    txt(62,499,v,17,B,True,lim=835)
    c.show_page()
def point(x,d,t,v,w=310):
    txt(x,d,t,21,N,True,lim=w)
    texte(x,d+27,v,w,17,T,1.28)
rect(0,0,960,540,N);rect(48,45,40,40,M)
milieu(68,74,'P',27,N);txt(103,71,'PARC     /     JAVA',15,W,True)
txt(48,199,'Gestion intelligente',44,W,True)
txt(48,253,'de parkings',44,M,True)
texte(50,320,'Trois sites, un serveur central et une seule décision pour chaque place.',435,24,W)
motif(560,141,1.14)
txt(50,488,'Multi-threading et programmation réseaux     /     2026–2027',15,M,True)
c.show_page()
slide(2,'Qui obtient la dernière place ?','Problème')
for i,(titre,desc) in enumerate([('Sara','réserve la place 4'),('Amine','réserve la place 4'),('Agent P01','propose une entrée')]):
    rect(60,143+106*i,230,78,F);milieu(175,175+106*i,titre,21,B);milieu(175,201+106*i,desc,17,T,False)
    fleche(295,182+106*i,450,287)
rect(452,223,155,128,N);milieu(529,281,'Place 4',22,W);milieu(529,311,'Libre au départ',16,M,False)
fleche(608,287,685,287,G)
txt(783,291,'1',95,G,True,'c')
milieu(783,325,'décision acceptée',19,G)
pied('Le serveur vérifie la disponibilité au moment de l’écriture, sous verrou.')
slide(3,'Cinq processus Java pour la démonstration','Architecture')
dessiner(53,128,1.12,arch)
point(663,164,'UDP','Les trois agents transmettent le plan de leurs places.',245)
point(663,271,'TCP','Le serveur valide les mouvements simulés.',245)
point(663,375,'RMI','Swing consulte le service et gère les réservations.',245)
pied('Chaque agent possède un identifiant de site et une instance de simulation.')
slide(4,'Où interviennent les threads ?','Multithreading')
for i,(titre,items) in enumerate([('Agent',['Simulation périodique','Émission des états UDP','File et envoi TCP']),('Serveur',['Écoute UDP et TCP','8 travailleurs TCP','RMI et surveillance']),('Client',['Clics et dessin sur l’EDT','Appels sur un autre thread','Retour par invokeLater'])]):
    x=44+i*296
    rect(x,145,277,267,F)
    rect(x,145,277,62,N if i==1 else B)
    txt(x+21,184,titre,23,W,True)
    for j,v in enumerate(items):
        rect(x+19,242+57*j,8,8,G);txt(x+39,253+57*j,v,16,T,True,lim=228)
pied('Le moniteur de GestionParkings protège les décisions communes aux sockets et à RMI.')
slide(5,'Une réservation en quatre gestes','Démonstration  /  Swing')
image(0,45,122,463)
point(566,157,'1   Chercher','Dans Parkings, filtrer puis ouvrir Voir détail.',343)
point(566,232,'2   Réserver','Choisir une place verte et la réserver.',343)
point(566,309,'3   Confirmer l’entrée','La réservation devient une occupation.',343)
point(566,385,'4   Libérer','Retrouver la sortie dans le journal.',343)
pied('Autre cas à montrer en direct     /     annuler une réservation avant l’entrée.')
slide(6,'Un seul gagnant, même avec 32 demandes','Démonstration  /  Concurrence')
dessiner(46,139,1.06,sequence,['Sara','GestionParkings','Amine','Journal'],msgs)
txt(643,224,'1 / 32',65,G,True)
point(644,271,'Succès observé','Le test synchronise le départ de 32 threads sur une même place libre.',245)
txt(644,401,'./parking.sh test',16,B,True,mono=True)
pied('Tout mouvement TCP fondé sur un ancien plan reçoit la version actuelle du site.')
slide(7,'Quand le parking devient-il complet ?','Démonstration  /  Alertes')
for i,(val,leg,col) in enumerate([('17','occupées',B),('3','réservées',O),('0','disponible',G)]):
    x=45+i*182
    rect(x,160,166,140,F)
    milieu(x+83,231,val,54,col)
    milieu(x+83,270,leg,19,N)
rect(45,331,530,21,S);rect(45,331,530*.85,21,B)
trait(469,313,469,364,N,2)
txt(469,386,'seuil de 80 %',15,N,True,'c')
point(624,185,'Occupation de 85 %','17 véhicules sont présents sur un site de 20 places.',276)
point(624,316,'Parking complet','Les 3 dernières places sont réservées. Aucune autre réservation ne peut aboutir.',278)
pied('Dans le client administrateur, modifier le seuil et consulter l’alerte enregistrée.')
slide(8,'P03 cesse de communiquer pendant 18 s','Démonstration  /  Panne')
trait(94,284,865,284,L,6)
for x,t,a,b,col in [(95,'0 s','Démarrage','3 agents',G),(338,'20 s','Pause','UDP et TCP',B),(570,'≈ 27 s','Hors ligne','P03 exclu du total',O),(854,'≈ 38 s','Retour','Plan restauré',G)]:
    c.new_path();c.arc(x,284,11,0,math.tau);couleur(col);c.fill()
    milieu(x,243,t,28,col);milieu(x,333,a,19,N);milieu(x,362,b,15,T,False)
txt(47,154,'./parking.sh demo pause',18,B,True,mono=True)
pied('Le délai de 7 secondes se calcule depuis le dernier message reçu par le serveur.')
slide(9,'Retrouver le parcours d’une réservation','Démonstration  /  Historique')
for i,(a,b) in enumerate([('Réservation','Place bloquée'),('Arrivée','Véhicule présent'),('Libération','Place disponible')]):
    x=46+299*i
    rect(x,149,264,111,F)
    milieu(x+132,194,a,22,N);milieu(x+132,226,b,17,G)
    if i<2:fleche(x+268,205,x+294,205)
point(50,324,'Journal du serveur','Une même référence relie les opérations. Le serveur relit le journal au redémarrage.',375)
point(505,324,'Export du client','Le CSV contient tous les événements visibles par le compte connecté, au-delà des 200 lignes de l’écran.',388)
pied('Montrer la différence de visibilité entre un utilisateur et un administrateur.')
slide(10,'Ce que garantit la maquette','Bilan')
point(48,167,'Une place, une réservation','Le serveur valide les changements sous verrou. Une référence périmée ne clôture pas une réservation plus récente.',395)
point(48,320,'Des interruptions visibles','Un site inactif quitte les totaux sans perdre ses réservations. Son retour rétablit la consultation.',399)
rect(499,136,416,290,N)
txt(527,179,'Périmètre pédagogique',23,M,True)
texte(527,224,'Comptes de démonstration et réseau local de confiance.',339,19,W)
texte(527,315,'Pour changer d’échelle, isoler les écritures par site et paginer l’historique.',339,19,W)
pied('Validation sur le poste de présentation     /     ./parking.sh test-reseau')
pdf.finish()
