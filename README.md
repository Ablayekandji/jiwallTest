# Jiwall — Suivi des observations de chantier

Service backend qui reçoit des observations en texte libre, les structure avec l'aide d'une IA, les rattache à des problèmes et conserve un historique fiable avec contrôle d'accès côté serveur.

Stack : Java 25, Spring Boot 4.2.1, Spring Security + JWT (JJWT), Spring Data JPA, MySQL 8.4, springdoc-openapi / Swagger UI, IA simulée, DeepSeek Flash ou Ollama (`qwen2.5:1.5b`). Tests : JUnit, MockMvc, H2.

## Lancer le service

Prérequis : Docker et Docker Compose. Copier `.env.example` vers `.env` puis renseigner les mots de passe et `JWT_SECRET` (32 caractères minimum).

```bash
cp .env.example .env
docker compose up -d --build
```

Services : `mysql`, `ollama`, `ollama-init` (télécharge `qwen2.5:1.5b`) et `api` sur `http://localhost:8080`.

Fournisseur IA dans `.env` : `AI_PROVIDER=simulated` (sans réseau), `deepseek` (renseigner `DEEPSEEK_API_KEY`, modèle `deepseek-flash`) ou `ollama` (`qwen2.5:1.5b`). Après modification : `docker compose up -d api`.

Swagger UI : `http://localhost:8080/swagger-ui.html`. Appeler `POST /api/auth/login`, puis **Authorize** avec le `accessToken` sans le préfixe `Bearer`.

Téléphones acceptés à la connexion : `770000001`, `0770000001`, `221770000001`, `+221 77 000 00 01` (normalisés en `221` + 9 chiffres). Utilisateurs créés au démarrage : `221770000000` (admin), `221770000001` (Amadou), `221770000002` (Fatou), `221770000003` (Moussa), `221770000004` (Ibrahima). Mots de passe : `SEED_ADMIN_PASSWORD` et `SEED_USER_PASSWORD` du `.env`.

## Lancer les tests

```bash
./mvnw test
```

49 tests, sans Docker : profil `test` sur H2, fournisseur IA `simulated`. Les tests réels DeepSeek Flash et Ollama ont été exécutés manuellement dans Docker sur le scénario complet.

## Modèle de données : observation vs problème

- **`Observation`** : ce qui est déclaré. Texte brut (`rawText`) **jamais modifié**, auteur, `observedAt`, `receivedAt`, statut (`RECEIVED`, `ATTACHED`, `NEEDS_CLARIFICATION`, `AI_FAILED`), problème rattaché, question de clarification et lien possible non confirmé (`possiblyRelatedProblemId`, exposé seulement si la cible est lisible).
- **`Proposal`** : résultat structuré de l'IA, stocké séparément du texte brut (projet, lot, pièce, nature, action, type d'action proposé, fournisseur/modèle, réponse brute).
- **`Problem`** : état métier consolidé. Projet, lot (nullable), pièce, nature, statut (`NEEDS_CLARIFICATION`, `OPEN`, `INTERVENTION_DECLARED`, `RESOLVED`), organisations externes concernées, résolution (`resolvedAt`, `resolvedById`).
- **`ProblemEvent`** : historique append-only (qui, quand, quoi) : type, acteur (`null` = système), dates, description, observation/organisation liée, ancien/nouveau statut.

Référentiel : `Organization` (`INTERNAL`/`EXTERNAL`, métier), `User` (téléphone unique, rôle, organisation), `UserProjectAssignment`, `Project`, `Lot`, `ProjectOrganization` (organisations externes du projet).

Observation 5 : aucun lot connu → aucune localisation inventée ; problème `NEEDS_CLARIFICATION` avec question de clarification et `possiblyRelatedProblemId` vers A302, sans événement sur le problème cible.

## IA et logique déterministe

**Laissé à l'IA** : extraire une proposition structurée du texte libre. Fournisseurs interchangeables derrière `ObservationAnalyzer` : simulé, DeepSeek (`deepseek-flash`, thinking désactivé), Ollama (`qwen2.5:1.5b`, JSON). Toute erreur d'appel ou de parsing marque l'observation `AI_FAILED` sans perdre le texte brut.

**Toujours déterministe** :
- localisation : `LocationResolver` cherche les références projet/lot dans le texte et le référentiel ; les codes IA ne créent jamais de localisation (un lot absent du texte est écarté) ;
- nature et garde-fous d'action ; une intervention déclarée n'est jamais une résolution confirmée ;
- transitions : intervention déclarée → `INTERVENTION_DECLARED` ; problème toujours présent constaté par un interne → `OPEN` ; **seul un ingénieur interne ou admin peut confirmer `RESOLVED`** ;
- rattachement à un problème existant ou création, question de clarification, lien possible ;
- organisations concernées : ajout automatique des organisations externes du projet dont le métier correspond à la nature (`INFILTRATION`/`LEAK` → plomberie), **uniquement si le lot est connu**, sans jamais retirer ; ajout/retrait manuel réservé aux internes du projet/admin et historisé ;
- déduplication : clé SHA-256 `(auteur, jour UTC de observedAt, texte normalisé)` ; un doublon retourne l'observation existante en `200` sans nouvel enregistrement ni appel IA ;
- contrôle d'accès et historique.

`qwen2.5:1.5b` étant peu fiable seul sur certaines formulations, des garde-fous déterministes encadrent sa proposition. DeepSeek Flash a donné de meilleurs résultats sur le scénario.

## Sécurité et endpoints

JWT HS256 (`JWT_SECRET`, 60 min par défaut), utilisateur rechargé en base à chaque requête. Rôles : `ADMIN`, `INTERNAL_ENGINEER`, `EXTERNAL_PROVIDER`.
- Interne : problèmes de ses projets ; admin : tous.
- Externe : problèmes de ses projets dont `concernedOrganizations` contient son organisation.
- Contrôle d'accès avant sauvegarde et avant appel IA pour une observation non autorisée ; filtrage des listes en base.
- Erreurs JSON centralisées (`400`, `401`, `403`, `404`, `405`, `409`, `500`), messages en français.

Endpoints :
- `POST /api/auth/login`, `GET /api/auth/me`
- `POST /api/observations`
- `GET /api/problems`, `GET /api/problems/{id}`
- `POST` / `DELETE /api/problems/{id}/organizations/{organizationId}`
- Swagger : `/swagger-ui.html`, `/v3/api-docs` (publics)

## Limites connues et ce qui manque

- Pas de Flyway (`ddl-auto: update`) ; pas de refresh token, révocation ni logout serveur ; HTTPS à prévoir en production.
- Pas d'endpoint pour répondre à une clarification, rattacher une observation en attente ou fusionner deux problèmes ; `possiblyRelatedProblemId` reste indicatif.
- Déduplication par jour : une relance identique le même jour (même auteur, même texte) est ignorée ; pas de clé d'idempotence client ni de fenêtre temporelle fine.
- Pas de question en langage naturel, pas de pagination ni de liste des observations.
- Ajout automatique d'organisation limité à la plomberie.
- Tests automatisés sur H2 avec IA simulée ; DeepSeek/Ollama testés manuellement, sans CI.
- `qwen2.5:1.5b` est lent sur CPU (~35 à 180 s par observation).

## Ce que je ferais avec 3 jours de plus

1. Workflow de clarification (réponse → rattachement/fusion) et confirmation des liens possibles.
2. Refresh token, révocation, HTTPS et audit de sécurité.
3. Migrations Flyway et tests Testcontainers (MySQL, Ollama, mock DeepSeek).
4. Question en langage naturel respectant les droits d'accès et déduplication par clé d'idempotence/fenêtre temporelle.
5. Pagination/filtres, observabilité et comparaison des fournisseurs IA.

## Temps passé

Environ **5 heures**. Ce qui a pris le plus de temps : la modélisation du domaine et les choix de conception (Observation / Proposal / Problem, statuts et transitions, organisations concernées, cas de clarification, frontière IA/déterministe, contrôle d'accès). Le reste : Docker (MySQL, Ollama), tests réels DeepSeek Flash / `qwen2.5:1.5b` et tests d'intégration.

## Outils d'IA utilisés

- **OpenCode avec DeepSeek V4.1 Flash** comme assistant de développement : architecture, génération et revue du code, tests, débogage, relecture.
- **DeepSeek API (`deepseek-flash`)** et **Ollama (`qwen2.5:1.5b`)** comme fournisseurs IA embarqués, testés sur le scénario complet.
