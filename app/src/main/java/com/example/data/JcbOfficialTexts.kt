package com.example.data

data class OfficialArticle(
    val number: String,
    val title: String,
    val body: String,
    val group: String
)

data class SanctionRow(
    val nature: String,
    val motifs: String,
    val authority: String
)

object JcbOfficialTexts {
    const val ADOPTION_FOOTER =
        "Fait à Bondoukou le 10 novembre 2019 — Pour l'Assemblée Générale, le Président : OUATTARA Anzoumana. " +
        "Légalisation de la signature : Mairie de Bondoukou — N° 2019/3818, Bousahima Ouattara (1er Adjoint au Maire), le 25/11/2019."

    val KEY_FIGURES = listOf(
        "Création" to "01 septembre 2019",
        "Adhésion membre actif" to "1 000 FCFA (badge + textes)",
        "Adhésion Bureau Exécutif" to "2 000 FCFA (badge + textes)",
        "Cotisation par réunion" to "200 FCFA / membre",
        "Durée de mandat" to "3 ans (renouvelable 1 fois)",
        "Caisse Trésorier" to "50 000 FCFA (plafond Art. 29)",
        "Seuil d'ouverture prêts" to "1 an + 500 000 FCFA en compte",
        "Solidarité décès membre" to "1 000 F / membre",
        "Solidarité père / mère" to "500 F / membre",
        "Solidarité enfant" to "1 000 F / membre"
    )

    val STATUTES_ARTICLES = listOf(
        OfficialArticle("Art. 1", "Constitution", "Il est créé conformément à la loi n° 60-315 du 21 septembre 1960 et au décret n° 72-746 du 24 novembre 1972 portant organisation des associations et d'éducation populaire, une association pour le développement socioculturel, dénommée : JEUNESSE CONSCIENTE DE BONDOUKOU.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 2", "Dénomination", "L'association dénommée JEUNESSE CONSCIENTE DE BONDOUKOU est apolitique. Cependant, elle se permet de demander l'aide des autorités locales dans l'insertion des jeunes.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 3", "But", "• Enregistrer tous les jeunes résidant dans le Gontougo.\n• Réunir la jeunesse et permettre une bonne orientation d'employabilité.\n• Inciter la jeunesse à se former pour baisser le taux de la délinquance juvénile.\n• Être les premiers assistants des affectés d'État dans le Gontougo.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 4", "Siège social", "Le siège de la JCB est installé à Bondoukou, au quartier Zanzan résidentiel, non loin de l'hôtel Mont Blanc. Toutefois, le siège peut être transféré ailleurs sur le territoire national si besoin est.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 5", "Organes", "La JCB comprend quatre (4) organes :\n• L'Assemblée Générale (AG)\n• Le Bureau Exécutif (BE)\n• La Trésorerie Générale (TG)\n• Le Commissariat aux Comptes (CC)", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 6", "Composition de l'AG", "L'Assemblée Générale est l'instance suprême de la JCB. Elle se compose de l'ensemble des membres convoqués et réunis à cette fin.", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 7", "Fonctionnement de l'AG", "L'AG se réunit au moins une (1) fois par an sur convocation du BE ou des 2/3 des membres. Le quorum est des 2/3 des adhérents présents ; à défaut, une nouvelle AG est convoquée à 15 jours d'intervalle et délibère quel que soit le nombre de présents. Elle peut se réunir en session extraordinaire en cas de nécessité ou à la demande des 2/3 des membres.", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 8", "Attributions de l'AG", "L'AG décide à la majorité absolue (50 % + 1). Elle définit la politique générale de la JCB, s'assure de sa saine administration, modifie les textes, renouvelle les organes et fixe le montant des cotisations.", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 9", "Composition du Bureau Exécutif", "L'association est administrée par un Bureau Exécutif responsable devant l'AG, composé de :\n• 1 Président\n• 1 Vice-Président\n• 1 Secrétaire Général\n• 1 Secrétaire Général Adjoint\n• 1 Trésorier Général (et adjoint selon RI Art. 21)\n• 1 Comité de Contrôle\n• 5 Conseillers", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 10", "Commissariat aux Comptes", "Les commissaires aux comptes (au nombre de deux) sont élus par l'AG. Ils suivent les mouvements de fonds ainsi que le fonctionnement de l'association et présentent un rapport au cours de l'AG qui approuve ou désapprouve le bilan du trésorier.", "Titre II : Organes & fonctionnement"),
        OfficialArticle("Art. 11", "Adhésion", "Peut être membre de la JCB toute personne physique : jeune ayant un métier ou dans la vie active, et acceptant les statuts et le règlement intérieur.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 12", "Perte de la qualité de membre", "La qualité de membre se perd par la démission conforme aux textes, l'exclusion prononcée par l'Assemblée Générale, ou le décès.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 13", "Exclusion", "Tout membre peut être exclu, quel que soit son statut ou son poste, pour non-respect des textes, non-respect des engagements envers la JCB, ou actes graves portant atteinte à la réputation ou à la vie de l'association.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 14", "Prise d'effet", "L'exclusion prend effet le jour même où la décision est prise en AG, que l'intéressé soit présent ou non.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 15", "Effet de l'exclusion ou démission", "Le membre exclu ou démissionnaire ne peut plus bénéficier des actions de la JCB ; sa carte de membre lui est retirée.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 16", "Responsabilité des membres", "Chaque membre est responsable des obligations de la JCB pour la période pendant laquelle il est membre, jusqu'à extinction de ses obligations.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 17", "Droits des membres", "• Participer aux AG avec droit de vote.\n• Se porter candidat aux postes des organes selon les conditions d'éligibilité (Art. 11 et 20).\n• Bénéficier des actions de l'association.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 18", "Devoirs des membres", "• Respecter les statuts et le règlement intérieur.\n• Se conformer aux décisions de l'AG.\n• Honorer ses engagements et verser régulièrement ses cotisations.\n• Participer aux Assemblées Générales.", "Titre III : Adhésion & exclusion"),
        OfficialArticle("Art. 19", "Mandat des organes", "Les responsables du Bureau Exécutif, de la Trésorerie Générale, du Commissariat aux Comptes et du Comité de Contrôle sont élus en AG pour un mandat de trois (03) ans renouvelable une seule fois (texte original : « deux (03) ans », confirmé à 3 ans par les Art. 12, 19 et 28 du RI).", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 20", "Conditions d'éligibilité", "• Être jeune, avoir un métier, résider à Bondoukou et être dans la vie active.\n• Avoir au moins 20 ans.\n• Jouir d'une bonne moralité.\n• Être à jour de ses cotisations.\n• Avoir participé à au moins 2/3 des AG lors du précédent mandat.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 21", "Vote", "Chaque membre dispose d'une voix unique. La majorité est de 2/3 des voix ; en cas d'égalité, une nouvelle consultation est organisée, puis un tirage au sort en cas de 2e égalité.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 22", "Quorum", "Le quorum requis pour les réunions des organes est la majorité des 2/3 de leurs membres.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 23", "Décisions", "Les décisions sont prises à la majorité des 2/3 des voix des membres présents.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 24", "Démission & destitution", "Tout membre d'organe peut démissionner par notification écrite. Il peut être poursuivi en cas de détournement de patrimoine, et destitué par l'AG pour fautes graves.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 25", "Gratuité des fonctions", "Les fonctions exercées au sein des organes ne sont pas rémunérées. Les frais de mission dans l'intérêt de l'association font l'objet de subventions approuvées par le Bureau Exécutif.", "Titre IV : Dispositions communes"),
        OfficialArticle("Art. 26", "Dissolution", "La dissolution de la JCB est décidée à la majorité des 2/3 des membres présents en AG si des situations exceptionnelles l'exigent.", "Titre V : Dispositions finales"),
        OfficialArticle("Art. 27", "Destination du patrimoine", "En cas de dissolution, le patrimoine de la JCB est destiné à une œuvre sociale du district du Zanzan choisie en AG.", "Titre V : Dispositions finales"),
        OfficialArticle("Art. 28", "Modification des statuts", "Les statuts peuvent être modifiés en AG si les 2/3 des membres le demandent.", "Titre V : Dispositions finales"),
        OfficialArticle("Art. 29", "Adoption", "Les présents statuts ont été adoptés par l'Assemblée Générale à Bondoukou.", "Titre V : Dispositions finales")
    )

    val BYLAWS_ARTICLES = listOf(
        OfficialArticle("Art. 1", "Buts du règlement", "Définir les modalités d'application des statuts de la JCB « Jeunesse Consciente de Bondoukou ».", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 2", "Objectifs", "• Aider les jeunes à s'insérer dans la vie active.\n• Faciliter la réception des affectés d'État et contribuer au rayonnement économique et sécuritaire de la commune.\n• Réveiller la conscience de la jeunesse sur l'importance du travail.\n• Promouvoir l'union et la paix entre les jeunes de toutes couches sociales.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 3", "Siège social & création", "Bondoukou, quartier Zanzan résidentiel, non loin de l'hôtel Mont Blanc. Adresse postale : 11 BP 1737 ABJ 11. Créée le 01 septembre 2019 à Bondoukou pour une durée illimitée.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 4", "Adhésion & droits", "Droit d'adhésion : 1 000 FCFA pour les membres actifs et 2 000 FCFA pour les membres du Bureau Exécutif ou autres membres (donnant droit à une carte/badge et une copie des statuts et règlement intérieur).", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 5", "Perte de qualité", "Décès, démission ou exclusion prononcée par l'Assemblée Générale.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 6", "Ressources de la JCB", "Droits d'adhésion, cotisations extraordinaires, recettes des contrats obtenus pour les jeunes, dons/legs/subventions, et cotisation par réunion fixée à 200 FCFA par membre actif et membre du bureau.", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 7", "Dépôt de fonds", "Fonds déposés sur un compte bancaire ou postal agréé par l'État. Note texte original : encaisse trésorier « au minimum 50 000 F » à l'Art. 7 (plafonnée à « ne peut excéder 50 000 F » à l'Art. 29).", "Titre I : Dispositions générales"),
        OfficialArticle("Art. 8", "Solidarité (cas de malheur)", "• Décès d'un membre : 1 000 F / membre.\n• Décès du père ou de la mère (reconnu et enregistré) : 500 F / membre.\n• Décès d'un enfant de l'adhérent : 1 000 F / membre.", "Titre II : Social & solidarité"),
        OfficialArticle("Art. 9", "Prêts aux membres", "Prêts sans intérêts après étude de moralité, fiabilité du projet et garantie/aval. Réservés aux membres à jour. La caisse peut être sollicitée à partir du 6e mois ; les prêts démarrent à partir du 12e mois d'adhésion (la JCB doit avoir 1 an d'existence et au moins 500 000 F sur son compte).", "Titre II : Social & solidarité"),
        OfficialArticle("Art. 10", "Postes à pourvoir", "• La présidence de la JCB\n• Le commissariat aux comptes\n• La présidence du comité de contrôle", "Titre III : Fonctionnement & élections"),
        OfficialArticle("Art. 11", "Éligibilité aux instances", "Être membre actif à jour, de bonne moralité, non suspendu dans les 2 dernières années, résident du Gontougo avec un métier ou dans la vie active, n'ayant pas exécuté deux mandats successifs. Conditionnement : 20 000 F.", "Titre III : Fonctionnement & élections"),
        OfficialArticle("Art. 12", "Durée des mandats", "Les dirigeants de la JCB sont élus pour une durée de 3 ans, rééligibles une seule fois.", "Titre III : Fonctionnement & élections"),
        OfficialArticle("Art. 13–16", "Procédure électorale", "Supervision par une présidente de séance (assistée d'une secrétaire et d'un assesseur). Candidatures reçues séance tenante. Bulletin secret à un tour, majorité simple. Second tour en cas d'égalité, puis tirage au sort.", "Titre III : Fonctionnement & élections"),
        OfficialArticle("Art. 17", "Engagements tiers", "La JCB ne peut être engagée vis-à-vis des tiers que par des actes signés par le Président, conservés aux archives.", "Titre III : Fonctionnement & élections"),
        OfficialArticle("Art. 18", "Assemblée Générale", "Organe suprême : modifie les statuts, approuve le RI, prononce la radiation, décide de la dissolution. Session ordinaire 1 fois/an ; quorum absolu (sinon nouvelle AG 15 jours après sans quorum).", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 19", "La Présidence", "Président élu pour 3 ans (rééligible 1 fois), responsable moral : représente la JCB, convoque et préside les AG/BE, cosigne les retraits avec Trésorier et Commissaire aux Comptes. Les Vice-Présidents assistent le Président et assurent l'intérim.", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 20", "Le Secrétariat Général", "Le SG rédige et diffuse les PV, gère correspondances, cartes d'adhésion et convocations, et est porte-parole du BE. Le SG Adjoint l'assiste, assure l'intérim et pilote la communication et les relations extérieures.", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 21", "La Trésorerie Générale", "Le Trésorier Général gère le patrimoine, recouvre cotisations et créances, conserve les pièces, rédige le rapport financier et cosigne avec le Président (avec avis des CC). Le TGA l'assiste et assure l'intérim.", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 22", "Les Commissaires aux Comptes", "Élus par l'AG, ils contrôlent la gestion financière du Trésorier Général et présentent un rapport patrimonial soumis à approbation lors de l'AG.", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 23", "Le Comité de Contrôle", "Instance d'appel contre les décisions du BE, contrôle les activités du BE et des CC, et assure l'intérim en cas de démission en bloc du BE avec élections sous 3 mois. Aucune fonction n'est honorifique.", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 24", "Catégories de membres", "• Membre de fait : jeune résidant ou ressortissant du Gontougo.\n• Membre de droit : adhère aux textes et s'acquitte du droit d'adhésion.\n• Membre actif : à jour de cotisations et régulier aux réunions.\n• Membre sympathisant : intéressé par les activités de la JCB.\n• Membre d'honneur : décerné par l'AG (rôle consultatif).", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 25", "Vote", "Vote sur présentation de la carte de membre, une seule voix par membre actif. Pas de vote par procuration ou correspondance (représentation admise uniquement avec carte + écrit de l'empêché).", "Titre III : Attributions des organes"),
        OfficialArticle("Art. 26", "Régime disciplinaire", "Sanctions graduées : Avertissement, Suspension du droit de vote, Blâme (Bureau Exécutif), Perte de poste de responsabilité et Radiation (Assemblée Générale). Voir tableau détaillé ci-dessous.", "Titre IV : Discipline"),
        OfficialArticle("Art. 27", "Modification des textes", "Seule l'AG extraordinaire peut modifier les statuts et le RI à la majorité des 2/3, sur initiative du BE ou du Comité de Contrôle.", "Titre V : Dispositions particulières"),
        OfficialArticle("Art. 28", "Prise de fonction", "Le Président élu pour 3 ans (rééligible 1 fois) entre en fonction 15 jours après son élection et publie à cette date la liste de son bureau.", "Titre V : Dispositions particulières"),
        OfficialArticle("Art. 29", "Plafond de caisse", "Les fonds sont déposés sur compte bancaire ou postal ouvert par le Trésorier Général et un membre mandaté. La disponibilité en caisse ne peut excéder 50 000 FCFA.", "Titre V : Dispositions particulières"),
        OfficialArticle("Art. 30", "Poste vacant", "En cas de vacance, le Président et les autres membres pourvoient collégialement par un membre actif ou par élection pour un poste à pouvoir.", "Titre V : Dispositions particulières"),
        OfficialArticle("Art. 31–32", "Relations & sections", "La JCB entretient des relations utiles avec les associations, pouvoirs publics et structures privées dans le respect mutuel. Les organes des sections suivent les mêmes dispositions.", "Titre V : Dispositions particulières"),
        OfficialArticle("Art. 33", "Conseillers", "Cinq (05) conseillers sont choisis par le Président du Bureau Exécutif (texte original : « deux (05) »).", "Titre V : Dispositions particulières"),
        OfficialArticle("Dispositions finales", "Dissolution & adoption", "En cas de dissolution, les fonds vont à une œuvre sociale choisie en AG. Les cas non prévus relèvent de la seule compétence de l'AG. Textes en vigueur dès adoption et diffusés partout où besoin sera.", "Titre VI : Dispositions finales")
    )

    val SANCTIONS_TABLE = listOf(
        SanctionRow(
            nature = "Avertissement",
            motifs = "Absences ou retards injustifiés • Non-participation aux activités • Retard de cotisation (2 mois)",
            authority = "Bureau Exécutif"
        ),
        SanctionRow(
            nature = "Suspension du droit de vote",
            motifs = "Cotisations non à jour en AG • Paiement partiel • Outrages publics envers des membres",
            authority = "Bureau Exécutif"
        ),
        SanctionRow(
            nature = "Blâme",
            motifs = "Insuffisance de production • Avoir fait l'objet de 5 avertissements",
            authority = "Bureau Exécutif"
        ),
        SanctionRow(
            nature = "Perte de poste",
            motifs = "Moralité douteuse • Incompétence • Non-paiement > 6 mois • Usage abusif des biens",
            authority = "Assemblée Générale"
        ),
        SanctionRow(
            nature = "Radiation",
            motifs = "Falsification de pièces • Faux et usage de faux • Inconduite notoire • Détournement de biens",
            authority = "Assemblée Générale"
        )
    )
}
