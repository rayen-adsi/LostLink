# LostLink

Plateforme distribuée d'objets perdus et trouvés pour un campus universitaire (Faculté des Sciences de Sfax).
Projet du cours **Développement d'applications réparties (DAR)**.

Un utilisateur déclare un objet **perdu** ou **trouvé**. Le serveur compare automatiquement les déclarations, propose des correspondances, notifie les personnes concernées et ouvre une conversation privée entre elles.

---

## Fonctionnalités

- **Compte utilisateur** : inscription, connexion, profil (un seul type d'acteur, pas d'administrateur).
- **Déclarations** : créer, modifier, supprimer un objet perdu ou trouvé, avec photo (PNG/JPEG, 2 Mo max).
- **Explorer** : parcourir et filtrer les déclarations publiques (catégorie, lieu, type).
- **Détails privés** : la « preuve de propriété » n'est visible que par le propriétaire de la déclaration.
- **Correspondances automatiques** : moteur de matching côté serveur, uniquement entre un objet PERDU et un objet TROUVÉ, sans doublon.
- **Notifications** : badge en temps quasi réel (rafraîchissement toutes les 5 s).
- **Messagerie privée** : chat TCP, accessible uniquement aux deux personnes d'une correspondance.
- **Clôture** : chaque propriétaire peut clore sa propre déclaration (« Marquer restitué » / « J'ai récupéré mon objet ») ; l'autre partie est notifiée.

Une correspondance est une **suggestion** : elle ne rend jamais un objet directement.

---

## Architecture

```
┌──────────────┐   RMI (synchrone)   ┌───────────────────────────┐
│  Client      │ ──────────────────► │  Serveur applicatif       │
│  JavaFX      │                     │  Auth / Report / Match /  │
│              │                     │  Notification (RMI)       │
│              │                     │          │                │
│              │                     │   JMS (ActiveMQ) async    │
│              │                     │   ├ report.created        │
│              │                     │   ├ match.found           │
│              │                     │   └ item.returned         │
│              │                     └──────────┬────────────────┘
│              │                                │ JDBC
│              │   TCP sockets       ┌──────────▼────────┐
│              │ ──────────────────► │  Serveur de chat  │──► MySQL 8
└──────────────┘                     │  (indépendant)    │
                                     └───────────────────┘
```

| Technologie | Rôle |
|---|---|
| **Java RMI** | Appels synchrones client → serveur (jeton de session en 1er paramètre de chaque appel) |
| **JMS / ActiveMQ Classic** | Événements asynchrones côté serveur (matching, notifications) ; broker embarqué |
| **Sockets TCP** | Serveur de chat indépendant (protocole texte `AUTH / HISTORY / SEND / QUIT`) |
| **MySQL 8 + JDBC** | Persistance (requêtes préparées) |
| **JavaFX 17** | Interface cliente |
| **Maven** | Projet multi-modules |

### Modules

| Module | Contenu |
|---|---|
| `lostlink-common` | Enums, DTO (records), interfaces RMI, constantes, protocole de chat |
| `lostlink-server` | Services RMI, DAO, sécurité, JMS, moteur de matching |
| `lostlink-client` | Application JavaFX |
| `lostlink-chat` | Serveur de chat TCP |
| `database` | `schema.sql`, `seed.sql` |

---

## Moteur de correspondance

Score de similarité entre une déclaration PERDU et une déclaration TROUVÉ :

```
S = 0.20 · Catégorie + 0.25 · Description + 0.25 · Lieu + 0.15 · Date + 0.15 · Caractéristiques
```

- **Description** : coefficient de Dice sur les mots normalisés.
- **Lieu** : même lieu = 100, même zone = 70, « Autre » = 30.
- **Date** : −10 points par jour d'écart ; objet trouvé avant la perte = 0.
- **Caractéristiques** : couleur / marque (50 si inconnu).

| Score | Résultat |
|---|---|
| ≥ 80 | `VERY_LIKELY` (très probable) |
| 60 – 79 | `POSSIBLE` |
| < 60 | non enregistré |

Un index `UNIQUE(lost_report_id, found_report_id)` combiné à `INSERT IGNORE` empêche tout doublon.

---

## Sécurité

- Mots de passe hachés avec **PBKDF2** (sel aléatoire).
- Requêtes SQL **préparées** uniquement.
- Sessions par **jeton** stockées en base ; l'identité est toujours résolue **côté serveur**.
- Autorisation vérifiée sur le serveur à chaque appel (jamais déduite du client).
- Chat : l'appartenance à la correspondance est revérifiée en base **à chaque message**.
- `private_details` renvoyé uniquement au propriétaire.
- Photos : vérification des octets magiques PNG/JPEG, taille limitée à 2 Mo.
- Lecteur de lignes borné et 200 clients maximum sur le serveur de chat.

---

## Prérequis

- **JDK 17**
- **Maven 3.8+** (ou celui intégré à IntelliJ IDEA)
- **MySQL 8**
- Aucune installation d'ActiveMQ : le broker est **embarqué** dans le serveur.

---

## Installation

### 1. Cloner

```bash
git clone <url-du-depot>
cd lostlink
```

### 2. Base de données

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p lostlink < database/seed.sql
```

Le jeu de données contient 18 lieux de la faculté (amphis, départements, bibliothèque, buvette, parking, restaurant…) et 11 catégories.

### 3. Configuration

Copier les fichiers d'exemple et renseigner vos identifiants MySQL :

```
lostlink-server/src/main/resources/config.properties.example → config.properties
lostlink-chat/src/main/resources/config.properties.example   → config.properties
```

Ces fichiers `config.properties` sont ignorés par Git.

Le client lit `lostlink-client/src/main/resources/client.properties` (hôte et ports RMI / chat, par défaut `localhost`, `1099`, `5555`).

### 4. Compilation

```bash
mvn clean install
```

---

## Lancement

Démarrer **dans cet ordre**, chacun dans son propre processus :

1. **Serveur applicatif** : `com.lostlink.server.ServerMain`
   Attendre la ligne `RMI OK` dans la console.
2. **Serveur de chat** : `com.lostlink.chat.ChatServerMain`
3. **Client** : `com.lostlink.client.Launcher` (peut être lancé plusieurs fois, un par utilisateur)

Sans le serveur de chat, la page Messages affiche « Messagerie indisponible ».

Pour une démonstration, ouvrir deux clients avec deux comptes : l'un déclare un objet perdu, l'autre le même objet trouvé, puis suivre la notification, la correspondance et la conversation.

---

## Tests

```bash
mvn test
```

7 tests JUnit 5 sur `MatchScorer` (catégorie, description, lieu, date, caractéristiques, seuils).

---

## Ports

| Service | Port |
|---|---|
| RMI Registry | 1099 |
| Chat TCP | 5555 |
| MySQL | 3306 |

---

## Limites connues

- Pas de TLS sur RMI ni sur le chat.
- Notifications par interrogation toutes les 5 s (pas de push).
- Broker JMS en mémoire, non persistant : les événements en cours sont perdus à l'arrêt du serveur.
- Modifier une déclaration ne relance pas le matching.
- Pas de changement de mot de passe.
- Déploiement multi-machines configurable mais non testé.

---

## Structure du dépôt

```
lostlink/
├── pom.xml
├── database/
│   ├── schema.sql
│   └── seed.sql
├── lostlink-common/
├── lostlink-server/
├── lostlink-client/
└── lostlink-chat/
```

## Auteurs

Projet réalisé par deux étudiants de la Faculté des Sciences de Sfax, dans le cadre du cours DAR.
