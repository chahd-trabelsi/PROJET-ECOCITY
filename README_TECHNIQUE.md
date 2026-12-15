# SmartWaste

Application de bureau JavaFX pour la gestion participative des déchets et de la propreté urbaine
(projet intégré COO / POO, thème ECOCITY, 2BI, IHEC Carthage). Le projet est un projet Maven qui suit
l'architecture MVC décrite dans le cahier de conception.

## Architecture (MVC en couches)

```
src/main/java/smartwaste
├── Main.java            point d'entrée JavaFX
├── model/               Modèle : entités métier (31 classes), enums/ (6), interfaces/ (4)
├── view/                Vue : composants graphiques réutilisables (Ui, EcoArt, PlanQuartier)
├── controller/          Contrôleur : un contrôleur JavaFX par écran FXML
├── service/             Façade SmartWasteService + traitements (signalements, cartographie, statistiques)
├── data/                DataManager (registre des listes), Persistance (fichier), DonneesDemo
└── util/                AppSession, SceneManager, Validator, MetierException
src/main/resources       fxml/ (écrans), css/style.css, art/ (illustrations)
src/test/java            tests JUnit : règles métier, sécurité, architecture
```

Sens des dépendances : `controller` → `service` → `model` / `data`. Les contrôleurs et les vues
n'accèdent jamais à `data`, et `model`, `service` et `data` n'importent pas JavaFX : le test
`ArchitectureTest` le vérifie à chaque `mvnw test`.

- `DataManager` : registre en mémoire des objets (identifiants, listes, ajouts, notifications, délais).
- `Persistance` : lecture/écriture du fichier de sauvegarde et migration des anciens noms de classes.
- `DonneesDemo` : jeu de données chargé au premier lancement.
- `Validator` : validations partagées (champs obligatoires, e-mail, mot de passe) ; toute erreur
  affichable à l'utilisateur est une `MetierException`.

## Prérequis

- JDK 25
- Connexion Internet pour le premier lancement du Maven Wrapper

## Lancer

À la racine du projet (avec un JDK 25 installé) :

```bash
.\mvnw.cmd javafx:run
```

Sous Linux/macOS, utilisez `./mvnw javafx:run` (au besoin : `chmod +x mvnw`). Au premier lancement, le wrapper télécharge Maven 3.10.3 et les bibliothèques Maven nécessaires; une connexion Internet est donc requise une seule fois pour la préparation. Les lancements suivants utilisent le cache Maven local.

Pour compiler et créer le JAR :

```bash
.\mvnw.cmd clean package
```

Pour lancer les tests métier :

```bash
.\mvnw.cmd test
```

## Premier lancement et profils de démonstration

- Administrateur de démonstration : `admin@smartwaste.tn` / `demo123`.
- Citoyen : `ahmed@smartwaste.tn` / `demo123`
- Ambassadrice : `mariem@smartwaste.tn` / `demo123`
- Équipe La Marsa : `equipe.marsa@smartwaste.tn` / `demo123`
- Équipe Carthage : `equipe.carthage@smartwaste.tn` / `demo123`
- Équipe Lac 1 : `equipe.lac@smartwaste.tn` / `demo123`

Les boutons de connexion remplissent les identifiants de démonstration disponibles. Le rôle est détecté automatiquement. L'inscription publique crée uniquement un compte citoyen. L'administrateur crée les comptes équipe depuis « Équipes & terrain » ; l'accès ambassadeur n'est jamais choisi à l'inscription.

Le bouton « Équipe » demande quelle équipe ouvrir. Une affectation est visible uniquement dans le compte rattaché à l'équipe choisie par l'administration. Après une affectation, l'administration voit l'adresse du compte destinataire; pour une équipe créée ensuite, il faut créer son accès dans « Équipes & terrain ».

Le bouton « Administrateur » rétablit le mot de passe `demo123` et le droit de gérer le catalogue du compte de démonstration `admin@smartwaste.tn` avant de remplir le formulaire. Cette action ne modifie que ce compte de démonstration et permet de se reconnecter si son mot de passe ou ses droits avaient été modifiés.

Le compte administrateur `demo123` sert uniquement à essayer l'application. Avant un usage réel, remplacez ce mot de passe depuis le profil administrateur par un mot de passe d'au moins 12 caractères.

## Quartiers et carte

Le champ Quartier accepte n'importe quel nom à l'inscription et dans le profil. Un nouveau quartier est créé automatiquement et enregistré localement. La carte fournie est un plan schématique interactif utilisant les coordonnées réelles des équipements ; elle ne télécharge pas de tuiles d'un fournisseur externe.

## Écrans et parcours

Connexion et inscription, avec une expérience adaptée à chacun des quatre rôles :

- **Administrateur** : file priorisée, validation ou rejet motivé, affectation, indicateurs de résolution, disponibilité des équipes, estimations d'impact, alertes de débordement, zones noires, scores de propreté, suivi, gestion des équipes et équipements, catalogue, coupons, journal et export CSV.
- **Citoyen** : signalements et suivi avec photos avant/après, carte et recherche de points, guide de tri, Eco-Troc, récompenses, historique de points, badges, progression, classement, notifications et profil.
- **Citoyen ambassadeur** : parcours citoyen complet, plus une file des nettoyages terminés de son quartier, examen des photos de preuve, validation et attribution de points. Un refus doit comporter un motif ; l'équipe reçoit une notification et peut remplacer la preuve avant une nouvelle validation.
- **Équipe de nettoyage** : espace terrain limité à ses propres interventions, consignes et coordonnées, ordre de passage calculé selon l'urgence et la proximité, démarrage, clôture avec photo après nettoyage et commentaire, remplacement d'une preuve refusée, historique et notifications.

Les capteurs sont simulés à partir de l'historique local de démonstration, conformément au cahier de conception. À l'affectation, l'administration choisit explicitement l'équipe compatible; l'intervention et sa notification apparaissent dans l'espace du compte lié à cette équipe. Les comptes d'équipe ne voient que leurs interventions. Les équipes de démonstration couvrent tous les types de déchets; les équipes réelles sont limitées à leurs équipements configurés. L'administration peut consulter, en lecture seule, l'espace d'une équipe. Les statistiques de kg et de CO₂ sont des estimations signalées comme telles dans l'interface.

## Stockage local et usage réel

Aucune base de données n'est nécessaire pour lancer cette version. Les comptes, signalements, équipes, interventions et récompenses sont conservés localement dans un fichier sérialisé avec remplacement atomique. Sous Windows, le fichier se trouve dans `%APPDATA%\SmartWaste\smartwaste.dat` (les photos importées sont conservées dans le dossier voisin `smartwaste-photos`). Les données restent au même endroit si l'application est lancée depuis Maven, Eclipse ou un autre dossier. Définissez la variable d'environnement `SMARTWASTE_DATA_FILE` pour choisir un autre emplacement.

Pour sauvegarder ou déplacer les données, copiez ensemble `smartwaste.dat` et `smartwaste-photos`. Si le fichier existe mais est illisible, l'application le conserve et signale l'erreur au lieu de le remplacer par des données de démonstration.

Cette version est exploitable localement sur un poste : les citoyens créent leur compte, l'administrateur crée les accès des équipes, et les droits ambassadeur découlent des points et de la fiabilité. Pour plusieurs ordinateurs qui partagent simultanément les mêmes dossiers, il faudra ensuite un serveur/API et un stockage centralisé. La carte et les coordonnées sont saisies ou fournies par les données de démonstration ; cette version ne fournit ni géolocalisation GPS automatique, ni synchronisation réseau, ni tuiles cartographiques externes.

## Interface

L'apparence reprend le style des interfaces fournies : navigation vert profond, fond ivoire, cartes arrondies, accents sauge et actions mises en évidence. Les styles sont dans `src/main/resources/css/style.css`.
