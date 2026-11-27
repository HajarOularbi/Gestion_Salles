GESTION DES RESERVATIONS DE SALLES - AIDE

CONTENU
  src/                  code source Java
  server.jar            serveur (port 5000)
  client.jar            client avec interface graphique Swing
  reservationdb.sql     export de la base ReservationDB (tables + donnees)
  logs.txt              journal des operations (cree par le serveur)
  reservations.dat      sauvegarde binaire des reservations

PREREQUIS
  Java 17+ ; MySQL ou MariaDB (XAMPP) ; driver mysql-connector-j (jar)
  Mettre le jar du driver dans le dossier lib/ (a cote de server.jar).
  Le nom du fichier n'a pas d'importance. Version testee : 8.4.

1. BASE DE DONNEES
  Dans phpMyAdmin : onglet Importer, choisir reservationdb.sql, Executer.
  Ou en ligne de commande : mysql -u root -p < reservationdb.sql

  Comptes de test :
    admin@ensa.ma  / admin123  (ADMIN)
    hajar@ensa.ma  / user123
    sara@ensa.ma   / user123

  Connexion par defaut : utilisateur root, mot de passe vide, localhost:3306.
  Si le mot de passe MySQL n'est pas vide :
    java -Ddb.pass=MOTDEPASSE -cp "server.jar;lib\*" ReservationServer

2. LANCER LE SERVEUR (port 5000)
  Windows :
    java -cp "server.jar;lib\*" ReservationServer
  Linux / Mac :
    java -cp "server.jar:lib/*" ReservationServer

3. LANCER UN CLIENT (autant de fenetres que voulu)
  java -jar client.jar
  Autre machine : java -Dserver.host=IP_SERVEUR -jar client.jar

4. TEST DE CONCURRENCE (3 clients, meme salle, meme creneau)
  java -cp client.jar Launcher test localhost
  Resultat attendu : une seule reservation acceptee, les deux autres recoivent
  "Salle indisponible : creneau deja reserve."

5. COMPILER
  javac -encoding UTF-8 -d build src/*.java
  Creer server.jar avec Main-Class: ReservationServer
  Creer client.jar avec Main-Class: Launcher
  jar cfm server.jar manifest-server.txt -C build .
  jar cfm client.jar manifest-client.txt -C build .

FICHIERS GENERES
  logs.txt          date | utilisateur | operation | resultat
  reservations.csv  export CSV (bouton Exporter CSV)
  reservations.dat  sauvegarde binaire (boutons Sauvegarder / Lire)

POINTS CLES
  - Serveur : ServerSocket(5000), un thread ClientHandler (Runnable) par client
  - Echange d'objets Request / Response (Serializable) avec ObjectInput/OutputStream
  - Anti-conflit : bloc synchronized cote serveur + transaction JDBC avec
    SELECT ... FOR UPDATE sur la salle puis verification du chevauchement
    (debut < fin_existante ET fin > debut_existant)
  - Interface Swing non bloquante : SwingWorker (classe Async)
  - Perte de connexion : le client tente une reconnexion automatique, sinon
    affiche un message d'erreur
