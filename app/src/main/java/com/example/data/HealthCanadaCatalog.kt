package com.example.data

import com.example.model.HealthCanadaLaw
import com.example.model.UserRecipe

object HealthCanadaCatalog {

    val priorityAllergens: List<String> = listOf(
        "Arachides",
        "Noix",
        "Sésame",
        "Lait",
        "Œufs",
        "Poisson",
        "Crustacés & mollusques",
        "Soja",
        "Blé & triticale",
        "Moutarde",
        "Sulfites",
    )

    val storagePresets: List<String> = listOf(
        "Réfrigéré ≤ 4 °C",
        "Congelé ≤ -18 °C",
        "Ambiant (sec & scellé)",
        "Maintien au chaud ≥ 60 °C",
    )

    val laws: List<HealthCanadaLaw> = listOf(
        HealthCanadaLaw(
            id = "hc_internal_temps",
            title = "Températures internes de cuisson sécuritaires",
            domain = "Salubrité & Cuisson",
            referenceCode = "Santé Canada • Salubrité des aliments",
            summary = "Chaque catégorie d'aliment doit atteindre une température interne minimale mesurée au thermomètre numérique pour détruire les pathogènes (Salmonella, E. coli, Listeria).",
            mandatoryThreshold = "Volaille entière 82 °C • Morceaux de volaille 74 °C • Viandes hachées & porc 71 °C • Poissons 70 °C • Réchauffage 74 °C",
            requirements = listOf(
                "Volaille entière : au moins 82 °C (180 °F) dans la partie la plus épaisse de la cuisse ou poitrine.",
                "Morceaux de volaille, œufs préparés & mélanges farcis : au moins 74 °C (165 °F).",
                "Bœuf, veau, agneau hachés et porc : au moins 71 °C (160 °F).",
                "Poissons & fruits de mer : 70 °C (158 °F) jusqu'à chair opaque.",
                "Les restes ou plats préparés à réchauffer doivent atteindre 74 °C (165 °F) rapidement.",
            ),
            commercialTip = "Consignez la température mesurée sur chaque lot commercial dans un registre HACCP.",
        ),
        HealthCanadaLaw(
            id = "hc_danger_zone",
            title = "Zone de danger & chaîne du froid (4 °C – 60 °C)",
            domain = "Chaîne du froid",
            referenceCode = "Règlement sur la salubrité des aliments au Canada (RSAC)",
            summary = "Entre 4 °C et 60 °C, les bactéries se multiplient très rapidement. Le refroidissement rapide et le maintien thermique sont obligatoires en production commerciale.",
            mandatoryThreshold = "Froid ≤ 4 °C • Congélation ≤ -18 °C • Chaud ≥ 60 °C • Max 2 h en zone tempérée",
            requirements = listOf(
                "Refroidir tout plat cuisiné de 60 °C à 20 °C en 2 heures maximum, puis de 20 °C à ≤ 4 °C en 4 heures.",
                "Ne jamais laisser d'aliments périssables plus de 2 heures à température ambiante (1 heure au-delà de 26 °C).",
                "Conserver les matières premières et produits finis réfrigérés à 4 °C ou moins, ou congelés à -18 °C.",
                "Pour un service chaud commercial, maintenir constamment à 60 °C ou plus.",
            ),
            commercialTip = "Précisez la mention « Garder réfrigéré à 4 °C ou moins » sur l'emballage lorsque la conservation est inférieure à 90 jours.",
        ),
        HealthCanadaLaw(
            id = "hc_allergens",
            title = "Déclaration des allergènes prioritaires",
            domain = "Allergènes",
            referenceCode = "RAD B.01.010.1 • Santé Canada / ACIA",
            summary = "Au Canada, les 11 allergènes alimentaires prioritaires, les sources de gluten et les sulfites (≥ 10 ppm) doivent être déclarés en langage clair dans la liste d'ingrédients ou sous « Contient : ».",
            mandatoryThreshold = "100 % des allergènes prioritaires déclarés en français et en anglais pour la vente",
            requirements = listOf(
                "Déclarer explicitement : arachides, noix, sésame, lait, œufs, poisson, crustacés/mollusques, soja, blé/triticale, moutarde et sulfites.",
                "Utiliser le nom usuel clair (ex. « blé », « lait », « œuf ») et non uniquement un dérivé technique comme « caséine » ou « albumine ».",
                "Ajouter la mention « Contient : ... » immédiatement après la liste des ingrédients.",
                "Signaler tout risque de contamination croisée (« Peut contenir : ... ») uniquement si des mesures de ségrégation ne suffisent pas.",
            ),
            commercialTip = "Vérifiez aussi les sous-ingrédients (bouillons, sauces Worcestershire, chocolats, margarines) qui cachent souvent du soja, du poisson ou du lait.",
        ),
        HealthCanadaLaw(
            id = "hc_labeling",
            title = "Étiquetage des ingrédients & durée de conservation",
            domain = "Étiquetage ACIA",
            referenceCode = "Règlement sur les aliments et drogues (RAD) & ACIA",
            summary = "Tout produit alimentaire préemballé vendu au Canada doit afficher une liste d'ingrédients classée par ordre décroissant de poids avant mélange.",
            mandatoryThreshold = "Ordre décroissant de poids • Date « Meilleur avant » si ≤ 90 jours • Quantité nette métrique",
            requirements = listOf(
                "Lister tous les ingrédients par ordre décroissant de leur proportion en poids au moment de la fabrication.",
                "Afficher la date « Meilleur avant » (AA MM JJ) et les instructions d'entreposage si la durée de conservation est de 90 jours ou moins.",
                "Indiquer le nom usuel du produit, la quantité nette (g ou ml) et le nom/adresse complète de l'entreprise ou du préparateur.",
                "Respecter l'étiquetage bilingue (français et anglais) pour la mise en marché commerciale au Canada.",
            ),
            commercialTip = "Indiquez les grammages exacts de chaque ingrédient dans votre fiche recette pour générer automatiquement l'ordre décroissant réglementaire.",
        ),
        HealthCanadaLaw(
            id = "hc_fop_nutrition",
            title = "Symbole nutritionnel sur le devant de l'emballage",
            domain = "Nutrition & Seuils",
            referenceCode = "Santé Canada • Étiquetage nutritionnel (2026)",
            summary = "Depuis le 1er janvier 2026, Santé Canada exige un symbole nutritionnel sur le devant des aliments préemballés atteignant ou dépassant les seuils de gras saturés, sucres ou sodium.",
            mandatoryThreshold = "Seuil général : ≥ 15 % VQ (ou ≥ 30 % VQ pour repas principaux) en gras saturés, sucres ou sodium",
            requirements = listOf(
                "Évaluer la teneur en sodium, sucres totaux et gras saturés par portion de référence.",
                "Pour un plat principal préemballé (≥ 200 g), le seuil déclencheur du symbole « Élevé en » est de 30 % de la valeur quotidienne.",
                "Réduire le sodium ajouté (bouillons réduits, herbes fraîches) permet souvent d'éviter le symbole « Élevé en sodium ».",
                "Fournir un tableau de la valeur nutritive exact sauf exemption (petites entreprises / vente directe sur place selon le format).",
            ),
            commercialTip = "Utilisez l'assistant Chef IA pour reformuler une recette commerciale trop riche en sodium ou sucres ajoutés avant l'approbation.",
        ),
        HealthCanadaLaw(
            id = "hc_haccp",
            title = "Traçabilité, lots & mesures préventives (PCP)",
            domain = "Production Commerciale",
            referenceCode = "RSAC • Plan de contrôle préventif (PCP)",
            summary = "Les exploitants commerciaux doivent pouvoir retracer leurs ingrédients (un pas en arrière) et leurs produits vendus (un pas en avant) avec un code de lot daté.",
            mandatoryThreshold = "Code de lot obligatoire • Registre de nettoyage & allergènes • Eau potable conforme",
            requirements = listOf(
                "Attribuer un code de lot unique à chaque batch de production commerciale.",
                "Documenter les étapes critiques de contrôle (CCP) : réception, cuisson, refroidissement et scellage.",
                "Séparer physiquement les allergènes prioritaires et valider le lavage entre deux productions.",
                "Maintenir une fiche technique signée et à jour pour chaque recette commercialisée.",
            ),
            commercialTip = "Chaque recette approuvée dans l'espace Commercial conserve ses notes de contrôle et sa liste d'étiquette prête pour votre dossier PCP.",
        ),
    )

    fun quickDeterministicPreCheck(recipe: UserRecipe): Pair<List<String>, List<String>> {
        val ok = mutableListOf<String>()
        val fixes = mutableListOf<String>()

        if (recipe.title.trim().length >= 3) {
            ok.add("Nom usuel renseigné : ${recipe.title.trim()}")
        } else {
            fixes.add("Renseigner un nom usuel clair (au moins 3 caractères).")
        }

        val hasQuantities = Regex("\\d+\\s*(g|kg|ml|cl|l|mg|oz|lb|pièce|c\\.)", RegexOption.IGNORE_CASE)
            .containsMatchIn(recipe.ingredientsSummary)
        if (hasQuantities && recipe.ingredientsSummary.trim().length >= 10) {
            ok.add("Ingrédients quantifiés pour classement décroissant par poids (ACIA).")
        } else {
            fixes.add("Indiquer le poids ou volume exact (g / ml) de chaque ingrédient pour permettre l'ordre décroissant légal.")
        }

        val combinedText = "${recipe.title} ${recipe.ingredientsSummary} ${recipe.stepsSummary}".lowercase()
        val needsHotCook = listOf("volaille", "poulet", "dinde", "canard", "porc", "bœuf", "boeuf", "viande", "haché", "poisson", "saumon", "œuf", "oeuf")
            .any { it in combinedText }

        if (needsHotCook && recipe.targetTempC < 70L) {
            fixes.add("Température cible (${recipe.targetTempC} °C) insuffisante : Santé Canada exige ≥ 70–74 °C (82 °C pour volaille entière).")
        } else if ("volaille" in combinedText || "poulet" in combinedText || "dinde" in combinedText) {
            if (recipe.targetTempC < 74L) {
                fixes.add("Volaille détectée : porter la température interne cible à ≥ 74 °C (morceaux) ou ≥ 82 °C (volaille entière).")
            } else {
                ok.add("Température interne sécuritaire conforme (${recipe.targetTempC} °C).")
            }
        } else {
            ok.add("Contrôle thermique renseigné (${recipe.targetTempC} °C).")
        }

        if (recipe.storageCondition.isNotBlank() && recipe.shelfLifeDays > 0) {
            ok.add("Entreposage et durée de conservation précisés (${recipe.storageCondition}, ${recipe.shelfLifeDays} j).")
        } else {
            fixes.add("Préciser les conditions d'entreposage (ex. Réfrigéré ≤ 4 °C) et la durée de conservation en jours.")
        }

        val detectedAllergens = detectPotentialAllergens(combinedText)
        val missingAllergens = detectedAllergens.filterNot { candidate ->
            recipe.allergens.any { it.equals(candidate, ignoreCase = true) }
        }
        if (missingAllergens.isNotEmpty()) {
            fixes.add("Allergène(s) prioritaire(s) détecté(s) mais non coché(s) : ${missingAllergens.joinToString(", ")}.")
        } else {
            ok.add("Déclaration des allergènes prioritaires Santé Canada cohérente.")
        }

        return ok to fixes
    }

    fun detectPotentialAllergens(lowercaseText: String): List<String> {
        val hits = mutableListOf<String>()
        if (listOf("arachide", "cacahuète", "beurre de cacahuète").any { it in lowercaseText }) hits.add("Arachides")
        if (listOf("amande", "noisette", "noix", "pistache", "pacane", "cajou").any { it in lowercaseText }) hits.add("Noix")
        if (listOf("sésame", "tahini").any { it in lowercaseText }) hits.add("Sésame")
        if (listOf("lait", "beurre", "crème", "fromage", "parmesan", "yaourt", "lactose").any { it in lowercaseText }) hits.add("Lait")
        if (listOf("œuf", "oeuf", "jaune d'oeuf", "blanc d'oeuf", "mayonnaise").any { it in lowercaseText }) hits.add("Œufs")
        if (listOf("poisson", "saumon", "morue", "thon", "anchois").any { it in lowercaseText }) hits.add("Poisson")
        if (listOf("crevette", "crabe", "homard", "moule", "huître", "pétoncle").any { it in lowercaseText }) hits.add("Crustacés & mollusques")
        if (listOf("soja", "soya", "tofu", "tamari", "edamame").any { it in lowercaseText }) hits.add("Soja")
        if (listOf("farine", "blé", "chapelure", "semoule", "pâte feuilletée", "gluten", "triticale").any { it in lowercaseText }) hits.add("Blé & triticale")
        if (listOf("moutarde").any { it in lowercaseText }) hits.add("Moutarde")
        if (listOf("vin blanc", "vin rouge", "vinaigre", "sulfite", "nitrite").any { it in lowercaseText }) hits.add("Sulfites")
        return hits
    }
}
