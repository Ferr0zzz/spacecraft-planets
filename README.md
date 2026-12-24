# SpaceCraft Planets

Addon Fabric pour **[SpaceCraft](https://github.com/yourcalico35-source/spacecraft)** (mod d'Oxilac) : sept planètes à
découvrir, placées différemment dans chaque monde. Créé par Feroz.

Ce projet est indépendant : SpaceCraft n'est pas inclus et reste la propriété de ses auteurs.

> **État : expérimental.** La version 1.1.0 n'a pas encore été testée en jeu. Sauvegardez vos mondes.

## Prérequis
| | Version |
|---|---|
| Minecraft | 26.2 |
| Java | 25 |
| Fabric Loader | 0.19.5 ou plus |
| Fabric API | pour 26.2 |
| SpaceCraft | 0.3.0 ou plus |

Le serveur et tous les joueurs installent SpaceCraft et l'addon.

## Les planètes
| Planète | Paysage | Gravité | Météo |
|---|---|---|---|
| Sylvara | jungle toxique en terrasses | 1 g | tempête de spores, pluie acide |
| Cryon | pics et crevasses de glace | 0,9 g | blizzard, aurore polaire |
| Pyrax | volcans et mers de lave | 1,2 g | éruption, tempête de cendres |
| Thalassa | océan, atolls, fosses | 1 g | orage électrique, marée lumineuse |
| Aridia | dunes, mesas, canyons | 1 g | tempête de sable, canicule |
| Umbra | îles flottantes dans la pénombre | 0,55 g | éclipse, pluie d'étoiles |
| Selene | lune à cratères, **sans air** (combinaison obligatoire) | 0,22 g | météores, éruption solaire |

Chaque planète a ses biomes, ses blocs, son minerai, ses créatures, son titan, ses ruines et une balise ancienne.

## Jouer
1. Fabriquer le **Scanner de signaux** (éclat d'améthyste, 2 lingots de cuivre, longue-vue, redstone).
2. Dans l'espace, viser une planète : le signal monte. La garder au centre 3 s la découvre et l'ajoute au GPS.
   Clic droit : changer de fréquence.
3. Toucher le cube d'une planète pour entrer dans son atmosphère. Sur place, le scanner mène à la balise ancienne.
4. Réunir les 7 fragments de signal pour fabriquer la **Balise de saut**.

Contre la météo, un toit ou le module adapté protège. Le **Module universel** (7 cœurs de titan) protège de tout.

## Commandes (opérateurs)
- `/planet <nom>` : atterrir au sol
- `/planet space <nom>` : aller en orbite près d'une planète
- `/planet reveal` : découvrir toutes les planètes
- `/planet weather <planète> <événement>` et `/planet weather clear`

## Compiler
1. Compiler SpaceCraft et copier `spacecraft-0.3.0.jar` dans `libs/`.
2. Lancer `./gradlew build` (Windows : `.\gradlew build`).
3. Le jar est dans `build/libs/`.

`python tools/gen_assets.py` puis `python tools/gen_worldgen.py` régénèrent les données, textures et reliefs (Pillow requis).

## Limites connues
- Textures provisoires ; les créatures utilisent les modèles de Minecraft.
- Les vaisseaux amarrés en groupe ou ancrés ne passent pas automatiquement entre l'espace et les planètes.
- Le relief et les balises n'apparaissent que dans les chunks nouvellement générés.

## Licence
[MIT](LICENSE) pour le code et les ressources de cet addon. Voir aussi [SECURITY.md](SECURITY.md) et
[CHANGELOG.md](CHANGELOG.md).
