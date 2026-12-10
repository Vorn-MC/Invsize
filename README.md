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
des tests unitaires (`./build.sh test`). Les builds Fabric et Forge ont été lancés sur
un serveur dédié : les mixins s'appliquent, le mod se charge et la config se crée.

L'affichage a été vérifié sur un client Fabric réel (Xvfb) : l'écran d'inventaire
affiche les lignes gagnées, les lignes verrouillées sont grisées, et les écrans de
conteneur (coffre, marchand) affichent aussi les lignes supplémentaires avec
défilement à la molette quand le panneau dépasse la fenêtre.

## Installation

1. Installer le loader (Fabric Loader + Fabric API, ou Forge).
2. Copier le jar dans `mods/`.
3. **Le client et le serveur doivent avoir le même `maxRows`.** Le serveur refuse la
   connexion d'un client dont la config diffère, avec un message explicite. C'est ce
   qui garantit que les deux côtés allouent le même nombre de slots.

Le jar est dans `fabric/build/libs/` ou `forge/build/libs/`.

## Téléchargement

Les jars prêts à l'emploi sont attachés aux releases GitHub :
<https://github.com/YoannDev90/Invsize/releases>

| Fichier | Pour |
|---|---|
| `invsize-0.1.0-fabric.jar` | Fabric Loader + Fabric API, Minecraft 1.20.1 |
| `invsize-0.1.0-forge.jar` | Forge 47.x, Minecraft 1.20.1 |

À placer dans le dossier `mods/` **du client et du serveur**. Le mod est requis des deux
côtés : sans lui, le client est refusé à la connexion.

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
  "showLockedSlots": true,
  "traderPrice": 24,
  "traderStock": 2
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
| `traderPrice` | 24 | émeraudes demandées par le marchand ambulant pour un item d'expansion ; `0` désactive l'offre |
| `traderStock` | 2 | nombre d'items d'expansion en stock chez le marchand ambulant |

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

Le mod n'impose aucune source : le pack décide où l'item apparaît (loot, commerce,
récompense de quête). Deux points d'entrée sont fournis :

- **marchand ambulant** — chaque marchand ambulant reçoit une offre
  `traderPrice` émeraudes → 1 item, avec `traderStock` en stock. Mettre
  `traderPrice` à `0` désactive l'offre.
- **exemple de datapack** — `examples/inventory-size-datapack/` contient des règles
  d'avancement et une recette de craft (`data/invsize/recipes/inventory_expansion.json`).
  Copier le dossier dans `saves/<monde>/datapacks/` ou dans le dossier `datapacks/`
  du serveur, puis `/reload`.

## Commandes

Permission niveau 2.

```
/invsize get [joueur]
/invsize set <joueur> <lignes>
/invsize add <joueur> <lignes>
/invsize flag <joueur> <flag> [true|false]
/invsize info
/invsize reload
```

`/invsize flag` pose (`true`, par défaut) ou retire (`false`) un flag `custom`, ce qui
permet de piloter les règles datapack depuis une commande ou un bloc de commande.

## API

### Fabric

```java
import dev.invsize.fabric.api.InventorySizeApi;

int rows = InventorySizeApi.rows(player);
int granted = InventorySizeApi.addRows(player, 1);   // saturant à maxRows
InventorySizeApi.setRows(player, 5);
InventorySizeApi.grantFlag(player, "quest_5");      // pour les règles "custom"
InventorySizeApi.revokeFlag(player, "quest_5");
InventorySizeApi.onRowsChanged((player, oldRows, newRows) -> {
    // notification après toute croissance ou rétrécissement
});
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

- **Les lignes supplémentaires apparaissent dans l'inventaire et dans les écrans de
  conteneur vanilla** (coffre, four, établi, marchand…) sous forme de bandeau sous les
  slots d'origine. Ce bandeau est affiché par-dessus le panneau : avec certains packs de
  ressources très travaillés, le raccord visuel peut être imparfait.
- **Au-delà de la hauteur de la fenêtre**, les écrans défilent à la molette si
  `allowScrollableGui` est vrai ; sinon les lignes du bas sortent de l'écran.
- **La progression est par joueur**, stockée dans le NBT du joueur.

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
