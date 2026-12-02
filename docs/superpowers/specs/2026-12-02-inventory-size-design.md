# Mod d'inventaire évolutif — design

Date : 2026-12-02
Statut : proposition, en attente de validation

## Intention et pourquoi

Un mod Minecraft qui rend la taille de l'inventaire configurable, dans l'esprit d'un
modpack : le pack author décide comment l'inventaire grandit, et les joueurs voient
leur inventaire s'agrandir en jouant.

Trois familles de comportement demandées :

1. **Taille fixe** — le pack impose une taille, identique pour tous.
2. **Taille dynamique** — la taille dépend de critères d'avancement (succès, niveaux,
   scoreboard, temps de jeu, dimension, objet obtenu).
3. **Taille croissante** — la taille augmente via du loot, des achats ou des échanges.

Contraintes explicites du demandeur : **multijoueur** et **config lisible par un
modpack**. L'approche retenue est **l'extension de l'inventaire vanilla** (lignes
supplémentaires dans l'écran d'inventaire existant), et non un sac séparé.

## Objectifs

- Le nombre de lignes de l'inventaire principal est configurable côté serveur, sans
  limite dure, avec des avertissements explicites au-delà des seuils raisonnables.
- La taille peut évoluer en jeu, sans déconnexion et sans perte d'items.
- Un pack author peut définir ses critères d'avancement en données, sans recompiler.
- Un pack author peut brancher n'importe quel système d'économie sur les paliers.
- Le mod fonctionne sur Fabric et Forge/NeoForge, de 1.20.1 à la dernière 1.21.x.

## Non-objectifs

- Modifier l'inventaire créatif (écran séparé, non concerné).
- Modifier les slots d'armure ou de main secondaire.
- Remplacer les mods de tri ou de transfert de stacks ; on cherche à ne pas les casser.
- Fournir un système d'économie, de loot ou de villageois. On fournit des points
  d'accroche ; le pack choisit ses mods.
- Fonctionner en client seul. Le mod est requis des deux côtés (voir Contraintes).

## Anti-objectifs

Le projet est un échec si :

- un joueur perd des items lors d'un changement de taille, d'une mort ou d'une
  reconnexion ;
- deux joueurs voient des tailles différentes de la même instance serveur ;
- un changement de taille en jeu provoque une désynchronisation, une duplication
  d'items ou une déconnexion ;
- un pack de 200 mods voit ses transferts de stacks (shift-click, hoppers, mods de
  tri) se comporter différemment qu'en vanilla.

## Contraintes

- **Autorité serveur.** La taille vit côté serveur. Le client ne fait que l'afficher.
  Toute valeur envoyée par le client est ignorée.
- **Multijoueur.** La taille est synchronisée à la connexion, au respawn, au changement
  de dimension et à chaque changement de valeur.
- **Multiloader.** Le code des slots et du GUI n'est pas partageable entre loaders ni
  entre versions de Minecraft. Seul le cœur (règles, persistance, calcul) l'est.
- **Mondes existants.** Un monde créé sans le mod doit s'ouvrir sans perte : les slots
  manquants sont complétés, les slots excédentaires sont traités selon la règle de
  rétrécissement.
- **Pas de dépendance optionnelle imposée** au pack (pas de Cardinal Components, pas
  de Curios). La persistance passe par le NBT du joueur.

## Approches considérées

### A. Étendre l'inventaire vanilla (retenue)

Lignes supplémentaires dans l'écran d'inventaire existant.

- Pour : c'est ce que le demandeur veut jouer ; aucun écran supplémentaire à apprendre.
- Contre : on touche `Inventory`, `InventoryMenu` et le rendu ; les mods qui comptent
  les slots (tri, transfert) sont exposés.
- Risque principal identifié : **le nombre de slots d'un menu est figé à sa création**.
  Changer la taille en jeu impose normalement de reconstruire `Player#inventoryMenu`,
  ce qui provoque les pires bugs (désync, slots fantômes).

### B. Inventaire vanilla intact + stockage étendu

Onglet ou sac séparé.

- Pour : très sûr, compatible.
- Contre : ce n'est plus l'inventaire ; le joueur doit ouvrir un onglet. Rejeté par le
  demandeur.

### C. Hybride

Quelques lignes vanilla + le reste en étendu.

- Pour : limite la casse.
- Contre : deux systèmes à maintenir, deux endroits où chercher ses items. Rejeté au
  profit de A, une fois le risque de A maîtrisé (voir la décision de conception
  ci-dessous).

### Stratégie multiloader / multiversion

Options :

1. **Un dépôt, un module commun + un module par loader, une branche par version**
   (modèle `MultiLoader-Template`). Simple à raisonner, duplication maîtrisée : le
   commun ne change pas d'une version à l'autre, seul le code de slots change.
2. **Stonecutter** (un seul code source, directives de préprocesseur par version).
   Moins de duplication, mais outil supplémentaire, et les erreurs de conditionnement
   sont difficiles à diagnostiquer.
3. **Un dépôt par version.** Zéro friction de build, mais trois fois la maintenance.

Retenu : **1**. Le commun est petit (config, règles, persistance, réseau) ; la partie
qui change vraiment est le GUI, et elle est de toute façon réécrite. Stonecutter pourra
être introduit plus tard si la duplication du commun devient pénible.

### Ordre de livraison

1. **1.20.1 / Forge + Fabric** — référence complète, avec tests.
2. 1.21.1 / NeoForge + Fabric.
3. Dernière 1.21.x / NeoForge + Fabric.

Le demandeur n'a pas tranché la référence ; 1.20.1 est proposé car c'est là que vivent
la majorité des gros modpacks actuels.

## Conception

### Décision centrale : slots alloués au maximum, verrouillés/déverrouillés

Plutôt que d'allouer dynamiquement les slots, **l'inventaire est toujours dimensionné
au maximum configuré**, et les lignes au-delà de la taille courante du joueur sont
*verrouillées*.

- `Inventory#items` a une taille fixe = `maxRows * 9 + 9` (lignes + hotbar), décidée au
  chargement de la config. Changer `maxRows` exige un redémarrage du serveur.
- Un slot verrouillé : `mayPlace` faux, `mayPickup` faux, `isActive` faux, rendu
  invisible (ou grisé, voir plus bas), refusé par `Container#canPlaceItem` et par
  `removeItem`.
- Grandir = déverrouiller des slots. Rétrécir = verrouiller, après avoir déplacé les
  items concernés.

Pourquoi : cela supprime la classe de bugs la plus dangereuse. Le menu n'est jamais
reconstruit, le nombre de slots ne change jamais en cours de session, et donc aucune
désynchronisation de contenu n'est possible. La synchronisation se réduit à « quel est
le nombre de lignes déverrouillées de ce joueur », une valeur qui ne peut pas
corrompre l'inventaire.

Coût : les slots verrouillés occupent de la mémoire et du réseau (stacks vides,
quelques centaines d'octets). Acceptable.

Conséquence : l'ordre des slots reste `hotbar 0-8`, `main 9-35`, `extra 36+`. La hotbar
garde ses index, donc `selected` et tout le code vanilla continuent de fonctionner.

### Modèle de données

Une seule formule, quel que soit le mode :

```
rows(joueur) = clamp(baseRows + bonusRules(joueur) + bonusConsommés(joueur), 0, maxRows)
```

Les « modes » sont des **presets** qui activent ou non les sources de bonus :

| Mode      | baseRows | règles | items/commandes/API |
|-----------|----------|--------|---------------------|
| `fixed`   | oui      | non    | non                 |
| `dynamic` | oui      | oui    | non                 |
| `growth`  | oui      | non    | oui                 |
| `combined`| oui      | oui    | oui                 |

`fixed` avec `baseRows = 6` est le comportement « taille fixe ». Les modes sont des
raccourcis de config : un pack peut les composer en cochant les deux booléens.

### Config

Un fichier unique, côté serveur, lisible et commenté : `config/inventorysize.json`.

```json
{
  "mode": "combined",
  "baseRows": 3,
  "maxRows": 9,
  "warnRows": 9,
  "loudWarnRows": 12,
  "perPlayer": true,
  "shrinkPolicy": "transfer_then_drop",
  "expansionItemRows": 1,
  "allowScrollableGui": true
}
```

- `maxRows` est la seule valeur qui exige un redémarrage.
- `warnRows` / `loudWarnRows` : seuils d'avertissement, **jamais de blocage** (voir
  ci-dessous).
- `perPlayer` : progression individuelle (défaut) ou taille uniforme du monde.
- `shrinkPolicy` : `transfer_then_drop` (défaut), `drop_only`, `refuse_shrink`.
- `allowScrollableGui` : autorise le défilement au-delà de la hauteur d'écran.

Le client reçoit la config dont il a besoin (seuils, `maxRows`, politique d'affichage)
au login ; il ne lit pas le fichier.

### Règles d'avancement (données)

Datapack : `data/<namespace>/inventory_size_rules/<id>.json`.

```json
{
  "when": { "type": "advancement", "advancement": "minecraft:end/kill_dragon" },
  "rows": 1
}
```

Types de prédicat prévus : `advancement`, `xp_level`, `scoreboard`, `playtime`,
`dimension_visited`, `item_obtained`, `custom` (posé par commande/API uniquement).

Les règles sont additives et sans ordre. Une règle `custom` sert de point d'accroche
aux packs qui veulent conditionner sur autre chose : le pack pose le flag via commande,
la règle le lit.

`/invsize reload` recharge config et règles ; les tailles sont recalculées et
synchronisées, sans redémarrage (sauf si `maxRows` a changé).

### Croissance par loot, achat, échange

Trois points d'entrée, pour couvrir les trois cas sans imposer un mod d'économie :

1. **Item** `inventory_expansion` (nom provisoire) : utilisable, consomme 1 item et
   déverrouille `expansionItemRows` ligne(s). Sa présence dans les loot tables est
   laissée au pack : on fournit l'item, le pack le place où il veut (loot, commerce
   villageois, récompense de quête).
2. **Commandes** : `/invsize get|set|add <cible> <lignes>`, permission niveau 2.
   C'est ce qu'un pack branche sur un achat (via un mod de commandes/économie).
3. **API** : `InventorySizeApi.addRows(player, n)`, `setRows`, `getRows`, plus un
   événement `onRowsChanged` annulable. Publiée dans le module commun, exposée par
   loader.

Les trois convergent vers la même opération interne, donc les garde-fous
(plafond, verrouillage, sync) sont identiques.

### Avertissements au-delà des seuils

Aucun blocage, conformément à la demande. Trois niveaux :

- `rows <= warnRows` : rien.
- `warnRows < rows <= loudWarnRows` : log serveur au chargement + ligne dans
  `/invsize get`. Le GUI s'affiche normalement.
- `rows > loudWarnRows` : en plus, un toast côté client à chaque connexion
  (« taille d'inventaire non supportée : risque de casse avec les mods de tri »),
  et un flag `unsupported: true` dans `/invsize info`.

Au-delà de la hauteur d'écran, si `allowScrollableGui` est vrai, l'écran d'inventaire
devient défilant (molette) ; sinon les lignes excédentaires existent mais ne sont pas
visibles, et `/invsize info` le signale explicitement. C'est le compromis honnête :
on n'empêche pas, mais on ne fait pas semblant que ça marche.

### Interface

- L'écran vanilla s'agrandit vers le haut quand des lignes sont déverrouillées.
- Les slots verrouillés sont **invisibles** par défaut ; option `showLockedSlots` pour
  les afficher grisés (utile pour montrer la progression au joueur).
- Au-delà de 6 lignes visibles, le panneau défile à la molette.
- Les effets de potion et le livre de recettes sont repositionnés en fonction de la
  hauteur réelle, pas de la hauteur vanilla.

### Persistance et cycle de vie

- Taille courante et bonus consommés : NBT du joueur (`Player#addAdditionalSaveData`),
  pas de capability ni d'attachment. Écrit une fois, lu au login.
- Mort : la taille est conservée (c'est une progression, pas un objet). Les items des
  slots déverrouillés tombent normalement via `Inventory#dropAll`.
- Changement de dimension : rien à faire, la taille suit le joueur.
- Rétrécissement (config ou commande) : les items des slots qui se verrouillent sont
  d'abord poussés dans les slots restants, puis (si ça ne suffit pas) jetés au sol aux
  pieds du joueur. Jamais supprimés. `refuse_shrink` annule l'opération à la place.
- Monde existant : `Inventory#load` complète la liste à `maxRows * 9 + 9` ; les slots
  au-delà de la taille du joueur sont verrouillés.

### Compatibilité

- `Container#getContainerSize()` renvoie la taille réelle, donc hoppers et droppers
  voient les slots supplémentaires. `canPlaceItem` refuse les slots verrouillés.
- `Inventory#getFreeSlot` est patché : sinon le ramassage au sol place les items dans
  les premiers slots libres, y compris verrouillés.
- `InventoryMenu#quickMoveStack` est réécrit pour ignorer les slots verrouillés et
  traiter les lignes supplémentaires comme la partie principale.
- Les mods de tri qui listent les slots du menu fonctionnent : le nombre de slots ne
  change jamais, seuls certains sont inactifs.
- L'inventaire créatif n'est pas touché.
- `AbstractContainerMenu` : le nombre de slots étant constant, la synchronisation de
  contenu reste celle de vanilla. Le seul paquet custom porte le nombre de lignes
  déverrouillées.

## Ce qui est laissé au builder

- Découpage exact des mixins/points d'injection par version.
- Format de sérialisation du paquet de synchronisation (taille fixe, un octet suffit
  jusqu'à 255 lignes).
- Choix du système de build (Gradle, `MultiLoader-Template`) et de la CI.
- Découpage des tests : tests unitaires sur la formule et les règles, tests de jeu sur
  le verrouillage et la persistance.
- Détails de rendu (texture des lignes supplémentaires, défilement).

## Questions ouvertes

1. **L'extension vaut-elle pour tous les écrans de conteneur, ou seulement pour l'écran
   d'inventaire ?** Un coffre, un four ou un établi affichent aussi l'inventaire du
   joueur, avec 36 slots codés en dur. Si on ne les étend pas, les items des lignes
   supplémentaires deviennent invisibles (et non déplaçables) tant qu'un coffre est
   ouvert. Proposition : étendre partout, ce qui implique de patcher chaque menu
   vanilla qui affiche l'inventaire du joueur, et pas seulement `InventoryMenu`.
2. **Forge sur 1.21.x : oui ou non ?** Le demandeur a dit « Forge au minimum ». Si Forge
   compte aussi pour 1.21, la matrice passe de 6 à 7 builds et Forge 1.21 s'ajoute au
   portage. Sinon la matrice actuelle (Forge sur 1.20.1, NeoForge au-delà) suffit.
3. **Progression par joueur ou par monde ?** Par joueur par défaut. Uniforme simplifie
   l'équilibrage d'un serveur mais interdit toute progression individuelle, et déplace
   le stockage de la taille du NBT du joueur vers les données du monde.
4. **L'item d'expansion est-il fourni par le mod, ou seulement l'API/les commandes ?**
   Fourni par défaut, sans loot table intégrée.
5. **Les slots verrouillés doivent-ils être visibles ?** Invisibles par défaut.
