# Politique de confidentialité d'Alarmanac

Dernière mise à jour : 19/12/2026. Le texte de référence est l'anglais de
[PRIVACY.md](PRIVACY.md) ; ceci en est la traduction française.

## En bref

Alarmanac ne collecte pas, n'enregistre pas sur un serveur, ne partage pas et ne vend
pas de données personnelles. L'application n'a pas l'autorisation d'accéder à
internet : elle ne peut donc envoyer des données nulle part. Il n'y a ni publicité,
ni statistiques d'utilisation, ni compte.

## Données que l'application utilise sur votre téléphone

| Donnée | Pourquoi | Enregistrée ? | Partagée ? |
|---|---|---|---|
| Vos alarmes (heure, jours de répétition, libellé, lecture des événements oui/non, sonnerie choisie, volume progressif, vibreur, couleur) | Pour sonner à la bonne heure, comme vous les avez réglées | Oui, uniquement dans le stockage privé de l'application sur votre téléphone | Non |
| Les options de l'application (format de l'heure, thème, agendas à ne pas lire) | Pour afficher l'application et lire les agendas comme vous l'avez choisi ; les agendas sont enregistrés sous forme de numéros internes, pas de noms | Oui, uniquement sur votre téléphone | Non |
| La liste des agendas de votre téléphone (nom, compte, couleur) | Pour vous laisser choisir les agendas à lire | Non : lue quand l'écran des options est ouvert | Non |
| Les événements du jour (titre, heure de début et de fin) | Pour les lire à voix haute après l'arrêt d'une alarme dont la lecture est activée | Non : lus au besoin et gardés seulement en mémoire pendant la lecture | Non |

L'accès à l'agenda (`READ_CALENDAR`) n'est demandé que la première fois que vous
activez la lecture des événements ou que vous touchez « Autoriser l'accès » dans le
choix des agendas. Vous pouvez le refuser ou le révoquer à tout moment : les alarmes
fonctionnent sans lui.

La lecture utilise le moteur de synthèse vocale installé sur votre téléphone. Le
texte des événements est transmis à ce moteur sur l'appareil ; la façon dont il
traite le texte dépend de son fournisseur.

## Sauvegardes

Vos alarmes et options peuvent être incluses dans la sauvegarde Android de votre
téléphone, si vous l'avez activée dans les paramètres du système. Les événements de
l'agenda n'en font jamais partie.

## Signalement de bugs

« Signaler un bug » dans l'application ouvre seulement une page GitHub dans votre
navigateur. Le formulaire est prérempli avec la version de l'application, la version
d'Android, le modèle du téléphone et la langue de l'application, et rien n'est envoyé
tant que vous ne l'envoyez pas vous-même sur GitHub, selon la politique de
confidentialité de GitHub.

Si l'application se ferme à cause d'une erreur, elle enregistre sur votre téléphone
un court rapport d'erreur (version de l'application et d'Android, modèle du
téléphone, langue de l'application et détails techniques de l'erreur ; aucune donnée
d'agenda ni aucun libellé d'alarme). Il ne fait pas partie des sauvegardes. Au
démarrage suivant, l'application vous demande si vous voulez l'envoyer : par e-mail,
avec votre propre application de messagerie, ou sur GitHub, dans votre navigateur.
Vous pouvez le lire et le modifier avant de l'envoyer. « Non merci » le supprime, et
un rapport de plus de 30 jours est supprimé sans demander. Rien n'est envoyé
automatiquement.

## Enfants

L'application ne s'adresse pas aux enfants et ne collecte de données sur personne.

## Modifications

Les modifications de cette politique sont visibles dans l'historique du dépôt et
dans les nouveautés de l'application.

## Contact

Écrivez à <alarmanac@gmail.com> ou ouvrez un ticket sur
<https://github.com/Alarmanac/Alarmanac/issues>.
