GESTION DES RESERVATIONS DE SALLES - AIDE

CONTENU
  src/                  code source Java (11 classes + Launcher)
  reservation.jar       application executable (client + serveur)
  reservationdb.sql     export de la base ReservationDB (tables + donnees)
  logs.txt              cree automatiquement par le serveur au premier lancement

PREREQUIS
  Java 17+ ; MySQL ou MariaDB ; driver mysql-connector-j (jar)
  Copier le driver dans le dossier lib/ sous le nom mysql-connector-j.jar
  (a cote de reservation.jar)

1. BASE DE DONNEES
  mysql -u root -p < reservationdb.sql

  Comptes de test :
    admin@ensa.ma  / admin123  (ADMIN)
    hajar@ensa.ma  / user123
    sara@ensa.ma   / user123

  Par defaut : utilisateur root, mot de passe vide, localhost:3306.
  Pour changer : java -Ddb.user=root -Ddb.pass=MOTDEPASSE -jar reservation.jar server

2. LANCER LE SERVEUR (port 5000)
  java -jar reservation.jar server

3. LANCER UN CLIENT (autant de fenetres que voulu)
  java -jar reservation.jar
  (autre machine : java -Dserver.host=IP_SERVEUR -jar reservation.jar)

4. TEST DE CONCURRENCE (3 clients, meme salle, meme creneau)
  java -jar reservation.jar test localhost
  Resultat attendu : une seule reservation acceptee, les deux autres recoivent
  "Salle indisponible : creneau deja reserve."

5. COMPILER
  javac -encoding UTF-8 -d build src/*.java
  jar cfm reservation.jar manifest.txt -C build .

FICHIERS GENERES
  logs.txt          date | utilisateur | operation | resultat
  reservations.csv  export CSV (bouton Exporter CSV)
  reservations.dat  sauvegarde binaire (boutons Sauvegarder / Lire)

POINTS CLES POUR L'EXAMEN
  - Serveur : ServerSocket(5000), un thread ClientHandler (Runnable) par client
  - Echange d'objets Request / Response (Serializable) avec ObjectInput/OutputStream
  - Anti-conflit : bloc synchronized cote serveur + transaction JDBC avec
    SELECT ... FOR UPDATE sur la salle puis verification du chevauchement
    (debut < fin_existante ET fin > debut_existant)
  - Interface Swing non bloquante : SwingWorker (classe Async)
  - Perte de connexion : le client tente une reconnexion automatique, sinon
    affiche un message d'erreur
