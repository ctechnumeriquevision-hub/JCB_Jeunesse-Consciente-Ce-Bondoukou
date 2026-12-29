package com.example.data

object JcbReferenceData {
    const val MONTHLY_DUES_FCFA = 200L
    const val ADHESION_MEMBER_FCFA = 1000L
    const val ADHESION_BOARD_FCFA = 2000L
    const val TREASURER_CASH_LIMIT_FCFA = 50000L
    const val LOAN_THRESHOLD_FCFA = 500000L
    const val SOLIDARITY_DECES_MEMBRE_FCFA = 1000L
    const val SOLIDARITY_DECES_PARENT_FCFA = 500L
    const val SOLIDARITY_DECES_ENFANT_FCFA = 1000L

    const val ASSOCIATION_NAME = "JCB – Jeunesse Consciente de Bondoukou"
    const val MOTTO = "La jeunesse en maturité"
    const val HEADQUARTERS = "Bondoukou, quartier Zanzan résidentiel (non loin de l'hôtel Mont Blanc)"
    const val POSTAL_ADDRESS = "11 BP 1737 ABJ 11"
    const val PHONE_CONTACTS = "04121480 / 07709956 / 57386200"
    const val FOUNDED_DATE = "01 septembre 2019"
    const val MANDATE_PERIOD = "Mandat : 3 ans (renouvelable 1 fois)"
    const val LEGAL_BASIS = "Loi n° 60-315 du 21 septembre 1960 & Décret n° 72-746 du 24 novembre 1972"
    const val LEGALIZATION_REF = "Mairie de Bondoukou — N° 2019/3818 (25/11/2019)"
    const val STATUTES_SIGNATORY = "OUATTARA Anzoumana (Président)"

    val MONTHS_FR = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    val COMMUNES = listOf(
        "Bondoukou", "Sorobango", "Laoudi-Bâ", "Gouméré",
        "Tabagne", "Tanda", "Nassian", "Koun-Fao", "Sandégué", "Transua"
    )

    val DEFAULT_SECTIONS = listOf(
        Section(
            id = "sec_bdk_centre",
            name = "Bondoukou Centre",
            code = "JCB-BC",
            commune = "Bondoukou",
            description = "Section centrale couvrant les quartiers administratifs, Zanzan et Hamdalaye.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "1er samedi du mois • 15h00"
        ),
        Section(
            id = "sec_zanzan_nord",
            name = "Zanzan Nord",
            code = "JCB-ZN",
            commune = "Bondoukou",
            description = "Section dédiée à la mobilisation des jeunes lycéens, étudiants et artisans du nord.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "2e dimanche du mois • 16h00"
        ),
        Section(
            id = "sec_sorobango",
            name = "Sorobango",
            code = "JCB-SRB",
            commune = "Sorobango",
            description = "Relais rural axé sur l'éducation, l'agriculture durable et la cohésion locale.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "Dernier samedi du mois • 10h00"
        ),
        Section(
            id = "sec_tanda",
            name = "Tanda",
            code = "JCB-TND",
            commune = "Tanda",
            description = "Antenne active sur l'entrepreneuriat des jeunes et les actions citoyennes.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "1er dimanche du mois • 14h30"
        ),
        Section(
            id = "sec_nassian",
            name = "Nassian",
            code = "JCB-NSN",
            commune = "Nassian",
            description = "Section engagée dans la protection de l'environnement et l'assainissement.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "3e samedi du mois • 10h00"
        ),
        Section(
            id = "sec_koun_fao",
            name = "Koun-Fao",
            code = "JCB-KF",
            commune = "Koun-Fao",
            description = "Section dynamique autour du sport, de la culture et de la formation numérique.",
            leaderName = "À désigner par le bureau",
            leaderRole = "Responsable de section",
            memberCount = 0,
            meetingSchedule = "2e samedi du mois • 15h00"
        )
    )

    val OFFICIAL_ORGANS = listOf(
        "L'Assemblée Générale (AG) — Instance suprême",
        "Le Bureau Exécutif (BE) — Administration & pilotage",
        "La Trésorerie Générale (TG) — Patrimoine & cotisations",
        "Le Commissariat aux Comptes (CC) — 2 commissaires élus"
    )

    val PUBLIC_EXECUTIVE_ROLES = listOf(
        ExecutiveMember(
            id = "exec_presidence",
            fullName = "1 Président & 1 Vice-Président (Adjoint)",
            position = "1. La Présidence",
            commission = "Bureau Exécutif • Représentation & orientation",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Responsable moral de la JCB : représente l'association devant les autorités, convoque et préside les AG/BE, veille aux textes et assure l'intérim via le Vice-Président.",
            orderIndex = 1
        ),
        ExecutiveMember(
            id = "exec_secretariat",
            fullName = "Secrétaire Général & Secrétaire Général Adjoint",
            position = "2. Le Secrétariat Général",
            commission = "Bureau Exécutif • Administration & communication",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Rédige et diffuse les PV, gère les correspondances et cartes d'adhésion, prépare les ordres du jour et assure la communication extérieure (SGA).",
            orderIndex = 2
        ),
        ExecutiveMember(
            id = "exec_tresorerie",
            fullName = "Trésorier Général & Trésorier Général Adjoint",
            position = "3. La Trésorerie Générale",
            commission = "Organe financier • Cotisations (200 F) & patrimoine",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Recouvre les cotisations et droits d'adhésion (1 000 F / 2 000 F), conserve les pièces comptables, gère le compte bancaire/postal et présente le rapport financier à l'AG.",
            orderIndex = 3
        ),
        ExecutiveMember(
            id = "exec_controle",
            fullName = "Présidence du Comité de Contrôle",
            position = "4. Le Comité de Contrôle",
            commission = "Instance d'appel & supervision interne",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Instance d'appel contre les décisions du BE, contrôle les activités du BE et des commissaires aux comptes, et assure l'intérim en cas de démission en bloc (élections sous 3 mois).",
            orderIndex = 4
        ),
        ExecutiveMember(
            id = "exec_commissariat",
            fullName = "Composé de deux (2) Commissaires aux Comptes",
            position = "Le Commissariat aux Comptes",
            commission = "Organe élu par l'AG • Audit des fonds",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Inspecte les mouvements de fonds et la gestion du Trésorier Général. Présente un rapport patrimonial à l'Assemblée Générale qui approuve ou désapprouve le bilan.",
            orderIndex = 5
        ),
        ExecutiveMember(
            id = "exec_conseillers",
            fullName = "Cinq (5) Conseillers choisis par le Président",
            position = "5. Les Conseillers",
            commission = "Bureau Exécutif • Appui & orientation stratégique",
            mandatePeriod = "3 ans (renouvelable 1 fois)",
            bio = "Accompagnent le Bureau Exécutif dans ses décisions, la cohésion sociale et la médiation auprès des membres et partenaires de la région du Gontougo.",
            orderIndex = 6
        )
    )

    val PUBLIC_VISION_POINTS = listOf(
        "Enregistrer tous les jeunes résidant dans le Gontougo et les aider à s'insérer dans la vie active (Art. 3 Statuts & Art. 2 RI).",
        "Réunir la jeunesse et permettre une bonne orientation d'employabilité tout en éveillant sa conscience sur l'importance du travail.",
        "Inciter la jeunesse à se former pour réduire durablement le taux de délinquance juvénile.",
        "Être les premiers assistants des affectés d'État dans le Gontougo et participer au rayonnement économique et sécuritaire de la commune.",
        "Promouvoir l'union, la solidarité et la paix entre les jeunes de toutes les couches sociales."
    )

    val PUBLIC_NEWS_PREVIEW = listOf(
        NewsItem(
            id = "preview_1",
            title = "Lancement de la plateforme numérique JCB",
            summary = "Centralisation des adhésions, des cotisations (200 FCFA / réunion), des textes officiels et des projets.",
            content = "La Jeunesse Consciente de Bondoukou met en place son espace numérique officiel pour renforcer la transparence administrative, faciliter le suivi des activités et accompagner chaque initiative portée par les membres.",
            category = "COMMUNIQUE",
            authorName = "Secrétariat Général",
            pinned = true
        ),
        NewsItem(
            id = "preview_2",
            title = "Appel à propositions : Projets Bondoukou",
            summary = "Soumettez vos initiatives en éducation, assainissement, entrepreneuriat ou numérique.",
            content = "Tous les membres validés sont invités à soumettre leurs projets dans le module dédié. Chaque initiative bénéficiera d'un examen structuré du bureau exécutif.",
            category = "ANNONCE",
            authorName = "Bureau Exécutif",
            pinned = false
        )
    )

    val PUBLIC_ACTIVITIES_PREVIEW = listOf(
        Activity(
            id = "act_preview_1",
            title = "Assemblée Générale d'Orientation",
            description = "Présentation de la feuille de route, revue des sections et renouvellement ou suivi des organes.",
            type = "REUNION",
            dateLabel = "Samedi 16 Janvier 2027",
            timeLabel = "15h00 – 17h30",
            location = "Siège social — Zanzan résidentiel, Bondoukou",
            organizer = "Bureau Exécutif",
            attendeeCount = 0
        ),
        Activity(
            id = "act_preview_2",
            title = "Journée Reboisement & Assainissement",
            description = "Action citoyenne conjointe avec les sections locales pour l'embellissement des artères.",
            type = "EVENEMENT",
            dateLabel = "Samedi 30 Janvier 2027",
            timeLabel = "08h00 – 12h00",
            location = "Avenue principale, Bondoukou",
            organizer = "Bureau Exécutif",
            attendeeCount = 0
        )
    )
}
