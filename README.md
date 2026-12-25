# ArmyBots 0.2.0 - Minecraft 1.21.11, Paper et Fabric

## État
- Le coeur (formations, niveaux, personnalités) est compilé et testé.
- **Le code Minecraft (common, paper, fabric) n'a PAS encore été compilé ni lancé.**
  Attends-toi à quelques erreurs : envoie-les-moi en entier.

## Compiler
Il faut Java 21 et Gradle 9.2.x.

    gradle -p paper build     -> paper/build/libs/   (à mettre dans plugins/)
    gradle -p fabric build    -> fabric/build/libs/  (à mettre dans mods/, avec Fabric API)

Sans rien installer : pousse le dossier sur GitHub, l'onglet Actions produit les deux jar.

## Commandes (opérateurs)
    /army                                   interface de création
    /army spawn 50 60 sword squads 10       nombre, niveau, kit, formation, variation
    /army attack Pseudo1 Pseudo2            un ou plusieurs joueurs
    /army attack @a                         tous les vrais joueurs
    /army attack team:rouge                 une équipe vanilla
    /army attack army:2 by 1                l'armée 1 attaque l'armée 2
    /army reform [id]                       retour à la formation initiale
    /army stop [id]                         arrêt immédiat
    /army revive [id]                       fait revenir les morts
    /army remove <id|all>
    /army list

Kits : sword, axe, bow, uhc, dia_smp, neth_smp, crystal, mace, elytra_mace
Formations : squads, blob, circle, rectangle, half_circle

Test de bataille : /army spawn 20 80 sword squads, déplace-toi, /army spawn 20 20 sword squads,
puis /army attack army:2 by 1 et /army attack army:1 by 2.
Une cible en créatif ou spectateur est ignorée.

## Pseudos et skins
Au premier démarrage, deux fichiers sont créés dans plugins/ArmyBots/ (Fabric : config/armybots/) :
- skins.txt : un nom de compte Minecraft par ligne, dont le skin sera copié (API Mojang). Redémarre ensuite.
- names.txt : pseudos imposés (sinon ils sont générés).

## Avant de tester
- server.properties : spawn-protection=0, sinon les bots ne peuvent pas poser de blocs près du spawn.
- Utilise une copie du monde : les cristaux et les ancres détruisent le terrain.

## Limites
- 250 bots par armée, 500 au total. Performances non mesurées.
- Le saut de wind charge et la réception sont simulés (pas de vrai projectile).
- UHC : pas de lave. Pas de vrai pathfinding.
- Les armées ne sont pas sauvegardées au redémarrage.
