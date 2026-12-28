package com.example.data

object JcbReferenceData {
    const val MONTHLY_DUES_FCFA = 200L
    const val ASSOCIATION_NAME = "JCB – Jeunesse Consciente de Bondoukou"
    const val MOTTO = "La jeunesse en maturité"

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

    val PUBLIC_EXECUTIVE_ROLES = listOf(
        ExecutiveMember(
            id = "exec_president",
            fullName = "Présidence de la JCB",
            position = "Président",
            commission = "Supervision & Orientation",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Garant de la vision, de l'unité et du rayonnement institutionnel de la Jeunesse Consciente de Bondoukou.",
            orderIndex = 1
        ),
        ExecutiveMember(
            id = "exec_vp1",
            fullName = "Vice-Présidence",
            position = "Vice-présidents",
            commission = "Responsabilités déléguées",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Appuient la présidence et coordonnent les pôles stratégiques auprès des sections locales.",
            orderIndex = 2
        ),
        ExecutiveMember(
            id = "exec_sg",
            fullName = "Secrétariat Général",
            position = "Secrétaire général",
            commission = "Administration & Adhésions",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Assure la gestion administrative, la validation des adhésions et l'archivage des documents officiels.",
            orderIndex = 3
        ),
        ExecutiveMember(
            id = "exec_sga",
            fullName = "Secrétariat Adjoint",
            position = "Secrétaires adjoints",
            commission = "Assistance administrative",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Rédaction des comptes rendus, suivi des convocations et coordination des présences.",
            orderIndex = 4
        ),
        ExecutiveMember(
            id = "exec_tresorier",
            fullName = "Trésorerie Générale",
            position = "Trésorier",
            commission = "Cotisations (200 FCFA) & Finances",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Enregistre, vérifie et confirme les cotisations mensuelles et produit les rapports financiers.",
            orderIndex = 5
        ),
        ExecutiveMember(
            id = "exec_activites",
            fullName = "Commission Activités",
            position = "Responsables",
            commission = "Gestion des activités & projets",
            mandatePeriod = "Mandat 2026 – 2028",
            bio = "Organise les rencontres, formations, campagnes citoyennes et le suivi opérationnel des initiatives.",
            orderIndex = 6
        )
    )

    val PUBLIC_VISION_POINTS = listOf(
        "Unir la jeunesse de Bondoukou autour des valeurs de maturité, de discipline et de responsabilité.",
        "Former des citoyens engagés et des leaders locaux compétents pour le développement du Gontougo.",
        "Encourager les initiatives communautaires durables en éducation, environnement, agriculture et numérique.",
        "Garantir une gouvernance transparente, traçable et respectueuse de la vie privée de chaque membre."
    )

    val PUBLIC_NEWS_PREVIEW = listOf(
        NewsItem(
            id = "preview_1",
            title = "Lancement de la plateforme numérique JCB",
            summary = "Centralisation des adhésions, des cotisations mensuelles (200 FCFA) et des projets locaux.",
            content = "La Jeunesse Consciente de Bondoukou met en place son espace numérique officiel pour renforcer la transparence administrative, faciliter le suivi des activités et accompagner chaque initiative portée par les membres.",
            category = "COMMUNIQUE",
            authorName = "Secrétariat Général",
            pinned = true
        ),
        NewsItem(
            id = "preview_2",
            title = "Appel à propositions : Projets Bondoukou 2026",
            summary = "Soumettez vos initiatives en éducation, assainissement, entrepreneuriat ou numérique.",
            content = "Tous les membres validés sont invités à soumettre leurs projets dans le module dédié. Chaque initiative bénéficiera d'un examen structuré du bureau exécutif.",
            category = "ANNONCE",
            authorName = "Commission Projets",
            pinned = false
        )
    )

    val PUBLIC_ACTIVITIES_PREVIEW = listOf(
        Activity(
            id = "act_preview_1",
            title = "Assemblée Générale d'Orientation",
            description = "Présentation de la feuille de route 2026, validation des commissions et lancement des sections.",
            type = "REUNION",
            dateLabel = "Samedi 16 Janvier 2027",
            timeLabel = "15h00 – 17h30",
            location = "Salle de conférences, Bondoukou Centre",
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
            organizer = "Commission Environnement",
            attendeeCount = 0
        )
    )
}
