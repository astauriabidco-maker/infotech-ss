# 🚂 Déploiement Railway - InfoTech Electronics

## 📋 CE QUI EST PRÊT

✅ **Dump de la base de données** : `railway-full-dump.sql` (139KB)
✅ **Configuration Railway** : `railway.toml`
✅ **Dockerfile** : Optimisé pour Railway
✅ **Variables d'env** : `.env.railway.example`

---

## 🚀 ÉTAPES DE DÉPLOIEMENT

### ÉTAPE 1 : Créer le projet Railway

1. Aller sur https://railway.app
2. Cliquer **"New Project"**
3. Sélectionner **"Provision PostgreSQL"**
4. Nommer le projet : **infotech-production**

### ÉTAPE 2 : Importer la base de données

1. Dans Railway, cliquer sur le service **PostgreSQL**
2. Aller dans **"Data"** → **"Query"**
3. Ouvrir le fichier `railway-full-dump.sql` de votre projet local
4. Copier **TOUT** le contenu (3661 lignes)
5. Coller dans l'éditeur Railway
6. Cliquer **"Run"**
7. ✅ Vérifier qu'il n'y a pas d'erreurs

**OU** utiliser la CLI (plus rapide) :
```bash
# Récupérer l'URL de connexion dans Railway → PostgreSQL → Connect
psql "postgresql://postgres:PASSWORD@HOST:PORT/railway" < railway-full-dump.sql
```

### ÉTAPE 3 : Vérifier les données importées

Dans Railway Query, exécuter :
```sql
-- Compter les utilisateurs
SELECT COUNT(*) FROM users;

-- Compter les produits
SELECT COUNT(*) FROM products;

-- Lister les catégories principales
SELECT id, name FROM categories WHERE parent_id IS NULL;
```

### ÉTAPE 4 : Ajouter le service Backend

1. Dans le projet Railway, cliquer **"New Service"**
2. Sélectionner **"GitHub Repo"**
3. Autoriser Railway à accéder à votre compte GitHub
4. Sélectionner le repository **infotech-ss**
5. Railway détectera automatiquement le **Dockerfile**

### ÉTAPE 5 : Configurer les variables d'environnement

Dans le service Backend → **"Variables"**, ajouter :

```bash
# Base de données (référence automatique)
DATABASE_URL=${{Postgres.DATABASE_URL}}

# JWT (IMPORTANT : générer un secret sécurisé)
JWT_SECRET=VOTRE_SECRET_JWT_MINIMUM_32_CARACTERES
JWT_EXPIRATION=86400000

# Stripe
STRIPE_SECRET_KEY=sk_test_VOTRE_CLE
STRIPE_PUBLIC_KEY=pk_test_VOTRE_CLE

# Cloudinary
CLOUDINARY_CLOUD_NAME=VOTRE_CLOUD_NAME
CLOUDINARY_API_KEY=VOTRE_API_KEY
CLOUDINARY_API_SECRET=VOTRE_API_SECRET

# Email Gmail
MAIL_USERNAME=votre-email@gmail.com
MAIL_PASSWORD=votre-app-password
MAIL_FROM=noreply@infotech.com

# Spring Profile
SPRING_PROFILES_ACTIVE=prod
```

### ÉTAPE 6 : Générer le domaine public

1. Dans le service Backend → **"Settings"**
2. Section **"Networking"**
3. Cliquer **"Generate Domain"**
4. Copier l'URL générée (ex: `infotech-backend-production.up.railway.app`)

### ÉTAPE 7 : Déployer

Railway va automatiquement :
1. Builder l'image Docker
2. Démarrer le service
3. Connecter à PostgreSQL

Suivre le déploiement dans **"Deployments"**.

### ÉTAPE 8 : Vérifier que tout fonctionne

```bash
# Health check
curl https://VOTRE_URL.up.railway.app/actuator/health

# Devrait retourner : {"status":"UP"}
```

```bash
# Test API Swagger
# Ouvrir dans le navigateur :
https://VOTRE_URL.up.railway.app/swagger-ui.html
```

```bash
# Test authentification
curl -X POST https://VOTRE_URL.up.railway.app/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@infotech.com","password":"admin123"}'
```

---

## 📝 AIDE-MÉMOIRE

### Générer un JWT secret sécurisé
```bash
openssl rand -base64 48
```

### Connecter à la base Railway (debug)
```bash
# Récupérer l'URL dans Railway → PostgreSQL → Connect
psql "postgresql://postgres:PASSWORD@HOST:PORT/railway"
```

### Voir les logs
Railway → Service Backend → **"Deployments"** → Cliquer sur le déploiement actif

### Redéployer
Git push sur main → Railway redéploie automatiquement

---

## ✅ CHECKLIST FINALE

- [ ] PostgreSQL provisionné sur Railway
- [ ] Base de données importée (`railway-full-dump.sql`)
- [ ] Données vérifiées (users, products, categories)
- [ ] Service Backend créé depuis GitHub
- [ ] Variables d'environnement configurées
- [ ] Domaine généré
- [ ] Health check répond OK
- [ ] Swagger UI accessible
- [ ] Login fonctionne

---

## 🎉 TERMINÉ !

Votre backend InfoTech est déployé sur Railway !

**URLs importantes :**
- Backend API : `https://votre-backend.up.railway.app`
- Swagger UI : `https://votre-backend.up.railway.app/swagger-ui.html`
- Health Check : `https://votre-backend.up.railway.app/actuator/health`

**Comptes de test :**
- Admin : credentials dans votre base de données
