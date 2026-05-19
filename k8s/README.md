# Kubernetes (namespace `capstone`)

Deploy **PostgreSQL**, **Spring Boot backend**, and **Vite/nginx frontend** with one command after you provide cluster secrets from your repo `.env`.

## Prerequisites

- `kubectl` and a working cluster (kind, minikube, EKS, etc.).
- [ingress-nginx](https://kubernetes.github.io/ingress-nginx/deploy/) installed **or** another controller that honors `spec.ingressClassName: nginx`.
- Docker images built and available to the cluster:
  - `capstone-backend:latest` (from `backend/Dockerfile`)
  - `capstone-frontend:latest` (from `frontend/Dockerfile`)

## 1. Secrets and cluster layout

Kustomize loads:

- **`k8s/secrets.env`** (gitignored) → Secret `capstone-env` — credentials, JWT, mail, `VITE_*`, `APP_*` URLs, etc.
- **`k8s/cluster-config.env`** (committed) → ConfigMap `capstone-cluster` — **non-secret** ports, `INGRESS_HOST`, `K8S_DB_URL`, Postgres host/port for probes and `kubectl kustomize` **replacements** (Ingress + Service + container ports).

Keep **`cluster-config.env`** aligned with the same port/host values you use in **`.env`** / **`k8s/secrets.env`** (e.g. `APP_PORT`, `INGRESS_HOST`, `K8S_DB_URL`).

You can maintain **`k8s/secrets.env`** manually or copy from the repo root:

```bash
cp ../.env k8s/secrets.env
```

Add **`APP_CORS_ALLOWED_ORIGINS`** if your root `.env` does not define it (comma-separated list). Include every browser origin you use, e.g. local Vite and Ingress:

```env
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173,http://capstone.local
```

**Important for Ingress + auth cookies**

The Ingress uses host **`capstone.local`**. The browser origin must appear in **`APP_CORS_ALLOWED_ORIGINS`** (with credentials, `*` is not allowed).

The backend pod loads **`DB_URL` from ConfigMap key `K8S_DB_URL`** (in-cluster Postgres). The `DB_URL` value inside **`secrets.env`** is for local Spring only and is not used by the Kubernetes backend Deployment.

### Health checks (probes)

| Workload | Probes |
|----------|--------|
| **postgres** | `pg_isready` startup, readiness, and liveness against `127.0.0.1:5432` |
| **backend** | HTTP `/actuator/health/readiness` (startup + readiness), `/actuator/health/liveness` (liveness) on port 8080 |
| **frontend** | HTTP `GET /` startup, readiness, and liveness on port 5173 |

### Autoscaling (HPA)

**backend**, **frontend**, and **postgres** use a **HorizontalPodAutoscaler** (`k8s/hpa.yaml`):

| Setting | Value |
|---------|--------|
| Min replicas | 2 |
| Max replicas | 4 |
| Scale metric | CPU average utilization **65%** (of each pod’s CPU *request*) |

| Workload | Controller | Notes |
|----------|------------|--------|
| backend | Deployment | Stateless |
| frontend | Deployment | Stateless |
| postgres | StatefulSet | One PVC per pod (`volumeClaimTemplates`). Service **`postgres`** still routes only to **`postgres-0`** so the backend JDBC URL (`postgres:5432`) is unchanged. Extra pods scale for capacity demos; they are not read replicas. |

**Prerequisite:** [metrics-server](https://github.com/kubernetes-sigs/metrics-server) must be running:

```bash
kubectl get apiservice v1beta1.metrics.k8s.io
kubectl get hpa -n capstone
kubectl top pods -n capstone
```

**minikube:** `minikube addons enable metrics-server`

**kind:** install metrics-server per the project docs for your cluster version.

After `kubectl apply -k k8s/`, the HPA keeps at least 2 pods per workload and adds pods (up to 4) when average CPU across pods exceeds 65% of the configured request.

## 2. Hosts file

```bash
# Replace with your Ingress external IP when ready
echo "127.0.0.1 capstone.local" | sudo tee -a /etc/hosts
```

For minikube: `minikube ip` → use that IP in `/etc/hosts` instead of 127.0.0.1 if you access via minikube tunnel.

## 3. Build images

`VITE_*` values are **baked in at image build time**.

```bash
# Example: minikube loads images built on the host
eval "$(minikube docker-env)"

docker build -t capstone-backend:latest -f backend/Dockerfile backend

docker build -t capstone-frontend:latest -f frontend/Dockerfile \
  --build-arg VITE_GOOGLE_CLIENT_ID="$(grep '^VITE_GOOGLE_CLIENT_ID=' k8s/secrets.env | cut -d= -f2-)" \
  frontend
```

The frontend bundle uses **same-origin** `/api` (empty `VITE_API_BASE_URL`). Ingress routes `/api` to the backend; the frontend nginx image proxies `/api` when you port-forward only the UI service.

## 4. Apply everything

From the **repository root**:

```bash
kubectl apply -k k8s/
```

Wait for Ingress to receive an address, then open **http://capstone.local** (or add the Ingress IP to `capstone.local` in `/etc/hosts`).

## Do I need `docker build` before `kubectl apply -k k8s/`?

**Yes, for a fresh cluster** (unless the nodes already have usable `capstone-backend:latest` and `capstone-frontend:latest`). The manifests use those image names with `imagePullPolicy: IfNotPresent`; the kubelet will not pull them from Docker Hub (they are local tags). Build (or build + push to your registry and change the `image:` fields) **before** or **after** `apply`; if you apply first, pods may sit in `ImagePullBackOff` / `ErrImageNeverPull` until the images exist on the node.

**After changing only YAML** (e.g. env, probes): `kubectl apply -k k8s/` is enough; use rollout restart below if you need new pods without spec changes.

**After changing application code** in the image: rebuild the image, then either rollout restart (same tag `latest` on the same node) or delete the pod so it is recreated.

## Rollout restart, stop, and start workloads

All commands use namespace **`capstone`**.

### Rollout restart (recreate pods with same Deployment)

```bash
kubectl rollout restart statefulset/postgres -n capstone
kubectl rollout restart deployment/backend -n capstone
kubectl rollout restart deployment/frontend -n capstone
```

Or in one line:

```bash
kubectl rollout restart deployment -n capstone
```

Watch status:

```bash
kubectl rollout status deployment/backend -n capstone
```

### Stop workloads (scale to zero — keeps Deployments/Services; no pods)

```bash
kubectl scale statefulset/postgres deployment/backend deployment/frontend --replicas=0 -n capstone
```

### Start workloads again (scale back up)

```bash
kubectl scale statefulset/postgres --replicas=2 -n capstone
kubectl scale deployment/backend deployment/frontend --replicas=2 -n capstone
```

### Stop everything in the namespace (delete all resources from this stack)

```bash
kubectl delete -k k8s/
```

This removes Deployments, Services, Ingress, PVC, and the generated Secret (namespace `capstone` remains unless you delete it separately).

### Delete only pods (they come back immediately from Deployments)

Usually you want **`rollout restart`** instead. If you still only want to delete running pods:

```bash
kubectl delete pods --all -n capstone
```

## Files

| File | Purpose |
|------|---------|
| `namespace.yaml` | Namespace `capstone` |
| `postgres.yaml` | Postgres StatefulSet + headless Service + primary Service (`postgres-0` only; port from `cluster-config.env`) |
| `hpa.yaml` | HPA for backend, frontend, and postgres (min 2, max 4, CPU 65%) |
| `backend.yaml` | API Deployment + Service; `DB_URL` from ConfigMap `K8S_DB_URL` |
| `frontend.yaml` | SPA Deployment + Service |
| `ingress.yaml` | Ingress host and backend/frontend service ports from `cluster-config.env` |
| `kustomization.yaml` | Secret + ConfigMap generators and replacements |
| `cluster-config.env` | Non-secret ports / `INGRESS_HOST` / `K8S_DB_URL` → ConfigMap + kustomize replacements |
| `secrets.env.example` | Template for `secrets.env` (copy to `secrets.env`, gitignored) |

## Troubleshooting

- **Image pull errors**: build images on the same nodes that run the workload, or push to a registry and set `image:` / `imagePullPolicy` accordingly.
- **Ingress 404**: confirm `ingressClassName: nginx` matches your installed class name.
- **CORS / login**: ensure `APP_CORS_ALLOWED_ORIGINS` exactly matches the browser origin (scheme + host + port).
