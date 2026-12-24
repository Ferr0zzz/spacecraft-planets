# Historique des versions

## 1.1.0

### Sécurité et fiabilité
- Découverte d'une planète : le serveur exige que le scanner soit tenu dans l'espace depuis au moins 2 s, au lieu de croire le client.
- La position d'une balise n'est envoyée qu'aux joueurs qui ont découvert la planète.
- Valeurs reçues du réseau bornées côté client (météo, positions des planètes).
- Balise de saut : l'arrivée ne peut plus se faire à l'intérieur du cube d'une planète.
- Totem des tempêtes : un par planète toutes les 5 minutes, et 3 titans vivants au plus par planète.
- Build : Gradle 9.7.1 avec somme de contrôle vérifiée, Loom en version fixe (1.18.3).

### Contenu
- SpaceCraft 0.3.0, positions des planètes tirées de la graine du monde, scanner de signaux, balises anciennes et Balise de saut.
- Trois nouvelles planètes : Aridia, Umbra, Selene.

## 1.0.0
Première version : quatre planètes (Sylvara, Cryon, Pyrax, Thalassa), faune, météo, titans, relief propre à chacune.
