# Inventory Size

Un mod Minecraft qui rend la taille de l'inventaire configurable, pensé pour les
modpacks et le multijoueur.

Trois façons de faire grandir l'inventaire :

- **taille fixe** — le pack impose une taille, identique pour tous ;
- **taille dynamique** — la taille dépend de critères d'avancement (succès, niveaux,
  scoreboard, temps de jeu, dimension visitée, objet obtenu) ;
- **taille croissante** — la taille augmente via un item trouvé en loot, acheté ou
  échangé, ou via une commande/API pilotée par un mod d'économie.

## État

| Minecraft | Loader | Construit | Démarre | Mixins appliqués |
|---|---|---|---|---|
| 1.20.1 | Fabric | oui | oui (serveur dédié) | oui |
| 1.20.1 | Forge 47.2.0 | oui | oui (serveur dédié) | oui |
| 1.21.1 | NeoForge + Fabric | non | — | — |
| 1.21.x | NeoForge + Fabric | non | — | — |

Le cœur (config, règles, résolution, persistance, rétrécissement) est couvert par
31 tests unitaires. Les builds Fabric et Forge ont été lancés sur un serveur dédié :
les mixins s'appliquent, le mod se charge et la config se crée. Le rendu de l'écran
d'inventaire n'a pas pu être vérifié visuellement dans cet environnement (pas de
client graphique) ; c'est le premier point à contrôler en jeu.

## Installation

1. Installer le loader (Fabric Loader + Fabric API, ou Forge).
2. Copier le jar dans `mods/`.
3. **Le client et le serveur doivent avoir le même `maxRows`.** Le serveur refuse la
   connexion d'un client dont la config diffère, avec un message explicite. C'est ce
   qui garantit que les deux côtés allouent le même nombre de slots.

Le jar est dans `fabric/build/libs/` ou `forge/build/libs/`.

## Configuration

`config/inventorysize.json`, créé au premier démarrage :

```json
{
  "mode": "combined",
  "baseRows": 3,
  "maxRows": 6,
  "warnRows": 6,
  "loudWarnRows": 9,
  "shrinkPolicy": "transfer_then_drop",
  "expansionItemRows": 1,
  "allowScrollableGui": true,
  "showLockedSlots": true
}
```

| Clé | Défaut | Effet |
|---|---|---|
| `mode` | `combined` | `fixed`, `dynamic`, `growth` ou `combined` |
| `baseRows` | 3 | lignes de départ, 3 = inventaire vanilla |
| `maxRows` | 6 | lignes allouées au maximum. **Seule clé qui exige un redémarrage** |
| `warnRows` | 6 | au-delà, avertissement dans les logs |
| `loudWarnRows` | 9 | au-delà, avertissement dans les logs et message au joueur |
| `shrinkPolicy` | `transfer_then_drop` | `transfer_then_drop`, `drop_only`, `no_shrink` |
| `expansionItemRows` | 1 | lignes gagnées par item d'expansion |
| `allowScrollableGui` | `true` | autorise le défilement si l'écran dépasse la fenêtre |
| `showLockedSlots` | `true` | affiche les lignes verrouillées en grisé |

Aucune limite dure : `maxRows` peut dépasser `loudWarnRows`, on avertit sans bloquer.

### Modes

| Mode | `baseRows` | règles datapack | item / commandes / API |
|---|---|---|---|
| `fixed` | oui | non | non |
| `dynamic` | oui | oui | non |
| `growth` | oui | non | oui |
| `combined` | oui | oui | oui |

## Règles d'avancement (datapack)

Un fichier par règle : `data/<namespace>/inventory_size_rules/<id>.json`.

```json
{
  "id": "dragon",
  "rows": 2,
  "when": { "type": "advancement", "advancement": "minecraft:end/kill_dragon" }
}
```

Les règles sont additives. Un même datapack peut aussi contenir un tableau
(`[ {...}, {...} ]`) ou un objet `{"rules": [ ... ]}`.

| `type` | Clés | Déclenche quand |
|---|---|---|
| `advancement` | `advancement` | le succès est obtenu |
| `xp_level` | `level` | niveau d'expérience ≥ `level` |
| `scoreboard` | `objective`, `min` (défaut 1) | score ≥ `min` |
| `playtime` | `ticks` | temps de jeu ≥ `ticks` (20 ticks = 1 s) |
| `dimension_visited` | `dimension` | le joueur est allé dans cette dimension |
| `item_obtained` | `item` | le joueur a eu cet item dans son inventaire |
| `custom` | `flag` | le flag a été posé par commande ou API |

Exemples :

```json
{ "id": "nether", "rows": 1, "when": { "type": "dimension_visited", "dimension": "minecraft:the_nether" } }
```

```json
{ "id": "rich", "rows": 1, "when": { "type": "scoreboard", "objective": "money", "min": 5000 } }
```

```json
{ "id": "quest_5", "rows": 1, "when": { "type": "custom", "flag": "quest_5" } }
```

`/invsize reload` recharge la config et les règles sans redémarrer (sauf si
`maxRows` change).

## Item d'expansion

`invsize:inventory_expansion` — clic droit, consomme 1 item et débloque
`expansionItemRows` ligne(s). Refusé (sans consommer) si le joueur est déjà au maximum.

Aucune loot table n'est fournie : le pack décide où l'item apparaît (loot, commerce
villageois, récompense de quête).

## Commandes

Permission niveau 2.

```
/invsize get [joueur]
/invsize set <joueur> <lignes>
/invsize add <joueur> <lignes>
/invsize info
/invsize reload
```

## API

### Fabric

```java
import dev.invsize.fabric.api.InventorySizeApi;

int rows = InventorySizeApi.rows(player);
int granted = InventorySizeApi.addRows(player, 1);   // saturant à maxRows
InventorySizeApi.setRows(player, 5);
InventorySizeApi.grantFlag(player, "quest_5");      // pour les règles "custom"
```

### Forge

Même API dans `dev.invsize.forge.api.InventorySizeApi`.

## Avertissements

- `rows <= warnRows` : rien.
- `warnRows < rows <= loudWarnRows` : avertissement dans les logs du serveur.
- `rows > loudWarnRows` : avertissement dans les logs **et** message au joueur.

Rien n'est bloqué. Au-delà de la hauteur de la fenêtre, l'écran d'inventaire défile
à la molette si `allowScrollableGui` est vrai.

## Limites connues

- **Les lignes supplémentaires n'existent que dans l'écran d'inventaire.** Les coffres,
  fours, établis et autres menus vanilla affichent toujours les 36 slots vanilla. Les
  items des lignes gagnées restent intacts et réapparaissent dans l'inventaire. C'était
  le lot 1 du plan ; c'est le prochain chantier.
- **Le shift-click ne remplit pas les lignes supplémentaires.** Il fonctionne comme en
  vanilla : les items vont dans les 36 slots d'origine. On peut déplacer les items des
  lignes supplémentaires manuellement.
- **La progression est par joueur**, stockée dans le NBT du joueur.
- Le rendu n'a pas été validé visuellement (pas de client graphique dans
  l'environnement de build).

## Compiler

Prérequis : JDK 17 (ou 21, le toolchain Gradle télécharge le 17 si besoin).

```bash
./build.sh test     # tests unitaires du cœur
./build.sh fabric   # jar Fabric
./build.sh forge    # jar Forge
./build.sh all
```

Les builds sont indépendants : `common/` (cœur sans Minecraft), `shared/`
(mixins et glue Minecraft communs aux loaders), `fabric/`, `forge/`.

## Architecture

```
common/   config, règles, résolution, persistance, plan de rétrécissement (sans MC)
shared/   mixins Inventory / Slot / InventoryMenu / écran d'inventaire + accès état
fabric/   bootstrap, réseau, commandes, item, API
forge/    idem avec les API Forge
```

Décision centrale : l'inventaire est **toujours alloué à `maxRows`**, et les lignes
non gagnées sont verrouillées (`mayPlace`, `mayPickup`, `isActive`). Grandir déverrouille,
le menu n'est jamais reconstruit, donc aucune désynchronisation de contenu n'est possible.
