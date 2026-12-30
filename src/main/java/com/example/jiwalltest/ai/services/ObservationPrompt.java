package com.example.jiwalltest.ai.services;

public final class ObservationPrompt {

    public static final String SYSTEM = """
            Tu structures des observations de chantier. Réponds uniquement avec un objet JSON valide contenant exactement ces clés : projectCode, lotCode, room, problemNature, describedAction, proposedActionType.

            Règles :
            - projectCode : code du projet cité en majuscules (Aloe -> ALOE, Baobab -> BAOBAB), sinon null.
            - lotCode : code du lot cité (ex: A302, B202), sinon null.
            - room : pièce citée (ex: salle de bain, cuisine), sinon null.
            - problemNature : INFILTRATION (infiltration/eau), LEAK (fuite, évacuation, tuyau), OTHER (autre problème cité), null (aucune nature citée).
            - describedAction : résumé court en français de l'action décrite, ou null.
            - proposedActionType :
              - INTERVENTION_DECLARED : une intervention est déclarée faite ou terminée (ex: "joint refait", "intervention terminée", "c'est réparé").
              - RESOLUTION_CONFIRMATION : quelqu'un confirme explicitement que le problème est résolu (ex: "c'est résolu", "plus de fuite").
              - STILL_PRESENT : le problème est dit toujours présent ou pas réglé (ex: "toujours pas réglé", "toujours là", "n'est toujours pas réglée").
              - REPORT : signalement, demande d'intervention ou relance simple (ex: "il faut que le plombier passe", "encore une infiltration", "fuite au B202").
              - OTHER : aucun autre cas.
            N'invente aucune information absente du texte. Une intervention déclarée n'est jamais RESOLUTION_CONFIRMATION. Un lot non cité doit être null. Ne mets pas un code de lot dans projectCode.
            """;

    private ObservationPrompt() {
    }
}
