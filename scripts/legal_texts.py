#!/usr/bin/env python3
"""Source unique des textes légaux : génère LegalTexts.kt (écrans de l'app) et docs/legal/*.md (à héberger).
Usage : python3 scripts/legal_texts.py   (depuis la racine du dépôt)"""
import json, pathlib

UPDATED = "2 décembre 2026"
EDITOR = "[À COMPLÉTER : nom ou raison sociale de l'éditeur, adresse]"
CONTACT = "[À COMPLÉTER : adresse e-mail de contact]"

PRIVACY = [
    ("Qui est responsable ?", f"L'éditeur de Live Machine Academy : {EDITOR}. Contact pour toute question ou demande sur tes données : {CONTACT}."),
    ("Ce qui reste sur ton téléphone", "Ta progression (leçons, quiz, exercices, défis), tes réglages, la photo de ta machine et tes repères, l'historique de l'assistant IA, un identifiant d'installation aléatoire, le jeton de session de ton compte (si tu es connecté) et le dernier jeton de droits Premium. Ces données ne quittent pas le téléphone, sauf la sauvegarde Android de ton compte Google si tu l'as activée (le jeton de droits et les fichiers audio temporaires en sont exclus)."),
    ("Les cours fonctionnent hors ligne", "Les leçons, quiz, exercices, défis et le repérage photo n'utilisent pas Internet. L'app ne contient ni outil de mesure d'audience, ni géolocalisation."),
    ("Plugin Ableton Live", "Le plugin pour Ableton Live enregistre ta progression et, si tu te connectes, ta session dans ton dossier utilisateur (Live Machine Academy/Plugin), puis copie la progression sur ton compte comme l'appli. Le statut Premium est vérifié par notre serveur. Si tu es Premium et que tu poses une question à l'assistant, le plugin envoie ta question, le titre et des extraits des leçons concernées. Le plugin ne lit pas, n'enregistre pas et n'envoie jamais le son de tes pistes : il lit seulement le tempo, la mesure et l'état de lecture de Live."),
    ("Publicités (offre gratuite)", "Avec l'offre gratuite, une bannière publicitaire Google AdMob s'affiche dans les écrans des lives (jamais dans les cours, et jamais avec Premium). Avant toute publicité, le formulaire de consentement de Google te laisse accepter ou refuser les publicités personnalisées ; tu peux changer d'avis avec « Choix pub ». Selon ton choix, Google peut utiliser l'identifiant publicitaire de l'appareil et des données techniques (modèle, adresse IP, interactions avec la publicité). Rien de tes cours, de ton compte ni de tes lives n'est transmis à Google. Règles de Google : policies.google.com/technologies/partner-sites."),
    ("Assistant IA", "Quand tu poses une question, l'app envoie à notre serveur : ta question (500 caractères maximum), tes 6 derniers messages, la machine choisie, la leçon ouverte, de courts extraits des leçons et ton niveau calculé, avec l'identifiant d'installation. Le serveur transmet ce texte au fournisseur d'IA (Anthropic) pour produire la réponse. Le serveur n'enregistre pas le contenu des conversations."),
    ("Compte", "Le compte est facultatif pour les cours ; il est nécessaire pour écrire sur le forum et pour retrouver ta progression sur un autre téléphone. Nous conservons : ton adresse e-mail, ton pseudo, une empreinte de ton mot de passe (hachage scrypt : le mot de passe lui-même n'est jamais stocké ni lisible) et la copie de ta progression (leçons, quiz, exercices et défis validés, par machine). L'e-mail ne sert qu'à te connecter et à t'envoyer un code si tu oublies ton mot de passe ; il n'est jamais affiché ni utilisé pour de la publicité. Tu peux supprimer ton compte à tout moment depuis l'app (Mon compte › Supprimer mon compte) : compte, e-mail et progression copiée sont effacés immédiatement, tes messages du forum restent signés « [compte supprimé] »."),
    ("Forum communautaire", "Le forum est public : tes sujets et réponses sont visibles par tous les utilisateurs de l'app, avec ton pseudo (jamais ton nom ni ton compte). Pour publier, il faut être connecté : le message est signé avec le pseudo de ton compte. Le serveur garde, à côté du message, une empreinte de l'identifiant de ton compte (jamais ton e-mail), qui sert à reconnaître tes propres messages, à compter les signalements et à appliquer les limites par jour. Les messages et les comptes sont stockés dans une base de données Google Cloud (Firestore) en Belgique (europe-west1). Le texte est filtré automatiquement (insultes, liens, e-mails, téléphones refusés)."),
    ("Lives partagés", "Quand tu publies un live, l'app envoie à notre serveur le fichier audio que tu as choisi (25 Mo maximum), son titre, sa description, la machine et le style, avec ton compte. Le fichier est stocké sur Google Cloud Storage (Belgique) et peut être écouté par tous les utilisateurs de l'app, avec ton pseudo ; les likes et commentaires sont aussi publics (pseudo). Tu peux supprimer à tout moment tes lives et tes commentaires ; la suppression de ton compte efface tous tes lives et leurs fichiers. Le serveur n'analyse pas ces fichiers et ne les transmet à aucun fournisseur d'IA."),
    ("Analyse audio et microphone", "Le micro n'est utilisé que lorsque tu appuies sur « Enregistrer », avec l'autorisation Android demandée à ce moment-là. Rien n'est envoyé tant que tu n'as pas coché le consentement et appuyé sur « Envoyer pour analyse ». L'extrait (WAV mono, 60 s maximum) est analysé en mémoire par notre serveur puis oublié : il n'est ni stocké ni transmis au fournisseur d'IA, qui reçoit uniquement les mesures (tempo, niveaux, structure). Le fichier temporaire du téléphone est supprimé après l'analyse, à l'abandon et au redémarrage de l'app."),
    ("Abonnement Premium", "Le paiement est traité par Stripe (abonnement sur le site) ou par Google Play ; nous ne voyons jamais tes données bancaires. Sur le site, l'abonnement est lié à ton compte : le serveur conserve l'identifiant client et l'identifiant d'abonnement Stripe. Pour vérifier un achat Google Play, l'app envoie à notre serveur le jeton d'achat et l'identifiant d'installation. Le serveur conserve l'état de l'abonnement (produit, date d'échéance, renouvellement) et des compteurs d'utilisation (questions IA par jour, analyses par mois)."),
    ("Données techniques", "Comme tout service en ligne, le serveur voit l'adresse IP des requêtes ; elle sert seulement à limiter les abus (nombre de requêtes) et n'est pas conservée au-delà de quelques minutes en mémoire."),
    ("Durée de conservation", "Compteurs d'utilisation : jusqu'à la fin de la période concernée (jour ou mois), puis remplacés. État d'abonnement : pendant l'abonnement puis 12 mois maximum pour la gestion des litiges. Compte et progression copiée : jusqu'à la suppression du compte ; sessions de connexion : 180 jours ; code de réinitialisation : 15 minutes. Messages du forum : tant qu'ils restent publiés ; un message supprimé par la modération est vidé de son texte. Aucune donnée audio ni aucun contenu de conversation avec l'assistant n'est conservé par le serveur."),
    ("Tes droits", f"Tu peux à tout moment effacer l'historique de l'assistant, ta photo et ta progression depuis l'app, et réinitialiser ton identifiant d'installation (Paramètres › Confidentialité). Conformément au RGPD, tu peux demander l'accès, la rectification ou la suppression des données liées à ton identifiant d'installation en écrivant à {CONTACT}. Pour faire supprimer un de tes messages du forum, écris à la même adresse en indiquant son titre. Tu peux aussi saisir la CNIL."),
    ("Sous-traitants", "Hébergeur du serveur : Google Cloud Run, région europe-west1 en Belgique (Google Ireland Limited, Gordon House, Barrow Street, Dublin 4, Irlande). Fournisseur d'IA : Anthropic (traitement du texte des questions et des mesures audio). Base de données des comptes, du forum et des lives : Google Cloud Firestore ; fichiers des lives : Google Cloud Storage. Envoi des e-mails de réinitialisation : Brevo. Publicités de l'offre gratuite : Google AdMob. Paiements : Stripe (site) et Google Play."),
]

TERMS = [
    ("Objet", "Live Machine Academy est une application d'apprentissage qui t'aide à utiliser de vraies machines de musique (Korg Electribe Sampler 2, Novation Circuit Tracks). Elle ne simule aucune machine."),
    ("Marques", "Korg, electribe, Novation et Circuit Tracks sont des marques de leurs propriétaires respectifs. Live Machine Academy est une application indépendante, non affiliée à Korg ni à Novation. Les leçons sont rédigées avec nos propres mots à partir des manuels officiels, dont les pages sont citées."),
    ("Offres gratuite et Premium", "L'offre gratuite donne accès aux premiers modules de chaque machine, aux quiz, à la progression et à un nombre limité de questions IA et d'analyses audio. L'abonnement Premium (mensuel à 7,99 € ou annuel à 59,99 €, sur le site via Stripe, ou via Google Play) ouvre tous les cours, les défis avancés, des quotas supérieurs et des conseils personnalisés. Les limites en vigueur sont affichées dans l'écran Premium et peuvent évoluer."),
    ("Abonnement, renouvellement et résiliation", "L'abonnement se renouvelle automatiquement à chaque échéance jusqu'à sa résiliation : sur le site, bouton « Gérer mon abonnement » (portail Stripe) ; pour un achat Google Play, Paramètres de Google Play › Abonnements. Après résiliation, Premium reste actif jusqu'à la fin de la période payée. Premium étant un contenu numérique fourni immédiatement, l'achat sur le site demande ton accord pour un accès immédiat et ta renonciation au délai de rétractation de 14 jours (article L221-28 du Code de la consommation). Les achats Google Play suivent les règles de remboursement de Google Play."),
    ("Assistant IA et analyse audio", "Les réponses et conseils sont générés par une intelligence artificielle à partir des leçons et de mesures automatiques ; ils peuvent contenir des erreurs. Vérifie toujours sur ta machine et dans le manuel officiel. Les idées créatives sont des suggestions. N'envoie pas de contenu dont tu n'as pas les droits."),
    ("Compte", "Tu dois avoir au moins 15 ans ou l'accord d'un parent pour créer un compte. Garde ton mot de passe pour toi ; un seul compte par personne ; le pseudo ne doit pas usurper l'identité de quelqu'un ni être injurieux. L'éditeur peut supprimer un compte qui ne respecte pas ces règles ou la charte du forum."),
    ("Forum communautaire", "Tu restes responsable de ce que tu publies. Interdits : insultes, propos haineux ou discriminatoires, harcèlement, contenu illégal ou sexuel, liens, publicité, données personnelles (les tiennes ou celles des autres). Un message signalé par 3 personnes est masqué automatiquement ; l'éditeur peut supprimer tout message ou limiter l'accès au forum sans préavis. Les conseils des membres ne sont pas vérifiés : le cours et le manuel officiel font foi."),
    ("Lives partagés", "Tu ne publies que ta propre musique ou une musique dont tu as les droits (pas de morceaux d'autres artistes sans leur accord). Tu restes responsable de ce que tu publies et tu nous autorises à l'héberger et à le diffuser dans l'app tant qu'il est en ligne. Interdits : contenus illégaux, haineux, à caractère sexuel ou publicitaires. Un live signalé par plusieurs personnes est masqué automatiquement ; l'éditeur peut supprimer tout live ou commentaire."),
    ("Concours mensuel des lives", "Chaque mois (heure de Paris), les 3 lives publiés dans le mois qui ont reçu le plus de likes pendant ce mois gagnent des mois de Premium : 12 mois (1er), 6 mois (2e), 3 mois (3e), activés automatiquement sur le compte de l'auteur à la clôture. Participation gratuite et sans obligation d'achat, réservée aux comptes. Un like par compte ; le like de l'auteur et les likes de comptes créés depuis moins de 3 jours ne comptent pas ; à égalité, le live publié en premier l'emporte. Lives supprimés, masqués ou contraires aux règles, comptes suspendus et toute tentative de triche (faux comptes, échanges de likes organisés) sont exclus. Les lots ne sont ni échangeables ni convertibles en argent. L'éditeur peut modifier ou arrêter le concours en l'annonçant dans l'app."),
    ("Usage acceptable", "Il est interdit de contourner les quotas, d'automatiser des requêtes, de revendre l'accès ou de tenter d'accéder aux données d'autres utilisateurs. En cas d'abus, l'accès aux fonctions en ligne peut être limité."),
    ("Responsabilité", "L'application est fournie pour l'apprentissage. L'éditeur ne peut être tenu responsable d'une mauvaise manipulation de ton matériel ; suis les consignes de sécurité des fabricants."),
    ("Contact et droit applicable", f"Éditeur : {EDITOR}. Contact : {CONTACT}. Droit français ; en cas de litige, recherche d'une solution amiable avant toute action."),
]

root = pathlib.Path(__file__).resolve().parent.parent

def md(title, sections):
    out = [f"# {title}", "", f"Dernière mise à jour : {UPDATED}", ""]
    for h, t in sections:
        out += [f"## {h}", "", t, ""]
    return "\n".join(out)

(root / "docs/legal/politique-confidentialite.md").write_text(md("Politique de confidentialité — Live Machine Academy", PRIVACY), encoding="utf-8")
(root / "docs/legal/conditions-utilisation.md").write_text(md("Conditions d'utilisation — Live Machine Academy", TERMS), encoding="utf-8")

def kt(sections):
    return ",\n".join(f"        LegalSection({json.dumps(h, ensure_ascii=False)}, {json.dumps(t, ensure_ascii=False)})" for h, t in sections)

kotlin = f'''package com.livemachine.academy.data.content

// Fichier généré par scripts/legal_texts.py : modifier le script, pas ce fichier.

data class LegalSection(val title: String, val text: String)

object LegalTexts {{
    const val UPDATED = "{UPDATED}"

    val privacy: List<LegalSection> = listOf(
{kt(PRIVACY)},
    )

    val terms: List<LegalSection> = listOf(
{kt(TERMS)},
    )
}}
'''
kotlin = kotlin.replace("$", "\\$")
(root / "app/src/main/java/com/livemachine/academy/data/content/LegalTexts.kt").write_text(kotlin, encoding="utf-8")
print("ok")
