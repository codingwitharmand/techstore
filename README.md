# Tech Store - Spring Boot Web App

Tech Store is a web application to manage a catalog of tech products (laptops, smartphones, tablets).
It is built with Spring Boot 3.5, Thymeleaf and Bootstrap 5.3 (with Bootstrap Icons), stores its data in PostgreSQL,
and ships with Docker Compose and a GitHub Actions pipeline.

## Features

- Product catalog with search, type filter, sorting and pagination
- User management: administrators create, edit, disable, unlock and delete accounts
- Three roles:
  - **Administrator**: full access, including user management
  - **Manager**: can add, edit and delete products
  - **Viewer**: read-only access to products
- Profile page where each user updates their details and password
- Security: BCrypt passwords, CSRF protection, POST-only changes, a strict Content Security Policy,
  account lockout after 5 failed sign-ins (15 minutes), and sessions that end immediately when an account is
  disabled, deleted, or has its role or password changed by an administrator
- Database schema versioned with Flyway, checked by Hibernate on start (`ddl-auto: validate`)
- Health checks at `/actuator/health` (liveness and readiness probes), graceful shutdown, non-root Docker image

---

## Getting Started

### Running with Docker Compose

```bash
cp .env.example .env      # then set the passwords in .env
mvn -B verify             # builds target/techstore.jar
docker-compose up --build -d
```

Open [http://localhost:8080](http://localhost:8080).

### First sign-in

On first start, when the database has no users, the app creates an administrator:

- username `APP_ADMIN_USERNAME` (default `admin`), email `APP_ADMIN_EMAIL`
- password `APP_ADMIN_PASSWORD`. If it is empty, a random password is generated and printed **once** in the logs:

```bash
docker-compose logs techstore | grep -A1 "Generated password"
```

Sign in, change the password from **Your profile**, then create the other accounts under **Users**.
Users can sign in with their username or their email.

### Running from the IDE

Start the app with the `local` profile. It uses the PostgreSQL database configured in `application-local.yaml`
and loads sample products.

---

## Configuration

Settings are read from environment variables (in Docker, from the `.env` file; see `.env.example`):

| Variable | Purpose |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | PostgreSQL database and credentials |
| `SPRING_PROFILES_ACTIVE` | `prod` (default) or `dev` |
| `APP_PORT` | Port published on the host (default `8080`) |
| `APP_ADMIN_USERNAME`, `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | First administrator, created only when there are no users |
| `SESSION_COOKIE_SECURE` | Set to `true` once the app is served over HTTPS |

> **Note:** Never commit `.env`. Generate strong secrets with `openssl rand -base64 32`.

### Profiles

- **`local`**: development from the IDE against a local PostgreSQL, with sample products and no template caching.
- **`dev`**: same as production plus the sample products and verbose logs.
- **`prod`**: no sample data, quiet logs.

### Database migrations

Migrations live in `src/main/resources/db/migration` and run automatically on start.
Sample products (`db/seed`) only load with the `local` and `dev` profiles.
A database created by an older version of the app (Hibernate `ddl-auto`) is detected and upgraded in place:
existing products are kept.

---

## Project Structure

- **`config`**: security (roles, login, session handling, headers) and `app.*` settings.
- **`product`**: product entity, repository, service, form and controller.
- **`user`**: user accounts, roles, login lockout, first administrator, user administration and profile pages.
- **`web`**: home and login routes, and helpers shared by the views.
- **`common`**: exceptions and small helpers.
- **`templates`**: Thymeleaf views sharing one layout (`fragments/layout.html`).

---

## VPS Configuration

To prepare your VPS for deployment, follow these steps:

### 1. Access Your VPS

Log in to your VPS via SSH. If you are using Hostinger, you can access the browser console directly via your HPanel:

```bash
ssh root@your-vps-ip
```

---

### 2. VPS Setup

Run the following commands to update and configure your VPS:

```bash
# Update and upgrade the system
apt update && apt upgrade -y

# Add a new user
adduser youruser

# Grant the new user sudo privileges
usermod -aG sudo youruser

# Configure the firewall
ufw allow OpenSSH
ufw enable
ufw status
```

---

### 3. Local Machine SSH Key Setup

Generate and copy an SSH key for secure access to the VPS:

```bash
# Generate SSH key
ssh-keygen -t rsa -b 4096 -f github-deploy-key -N ""

# Copy the public key to the VPS
ssh-copy-id -i github-deploy-key.pub youruser@your-vps-ip

# Test SSH access
ssh -i github-deploy-key youruser@your-vps-ip

# Print the private key (you'll need this for GitHub Actions)
cat github-deploy-key
```

---

### 4. Install Docker and Docker Compose on the VPS

Log in to your VPS as the newly created user and install Docker and Docker Compose:

```bash
ssh -i github-deploy-key youruser@your-vps-ip

# Install prerequisites
sudo apt install -y apt-transport-https ca-certificates curl software-properties-common

# Add Docker's official GPG key
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /usr/share/keyrings/docker-archive-keyring.gpg

# Add Docker repository
echo "deb [arch=$(dpkg --print-architecture) signed-by=/usr/share/keyrings/docker-archive-keyring.gpg] https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

# Install Docker and Docker Compose
sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io

# Add your user to the Docker group
sudo usermod -aG docker $USER

# Install Docker Compose
sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose

# Verify installation
docker --version
docker-compose --version

# Start and enable Docker
sudo systemctl start docker
sudo systemctl enable docker
```

---

### 5. Create Application Directory

Create a directory on the VPS for your application files:

```bash
sudo mkdir -p /opt/techstore
sudo chown -R $USER:$USER /opt/techstore
```

---

### 6. Configure the Firewall

Allow traffic on port 8080 (used by the app):

```bash
sudo ufw allow 8080/tcp
sudo ufw status
```

---

With these steps completed, your VPS is ready for deployment. You can now proceed to the CI/CD setup using GitHub Actions.

---

## CI/CD Pipeline

The application includes a GitHub Actions pipeline for continuous integration and deployment. You can view the full configuration file [here](.github/workflows/ci-cd.yml).
### Key Steps in the Pipeline

1. **Code Checkout**: The repository is cloned using the `actions/checkout` action.
2. **Java Setup**: Configures JDK 21 using the Temurin distribution.
3. **Maven Dependency Cache**: Speeds up builds by caching Maven dependencies.
4. **Build**: Runs the tests and packages the application (`mvn verify`).
5. **File Transfer**: Uses SSH to copy the application JAR, Docker Compose file, and Dockerfile to the VPS.
6. **Deployment** (pushes to `develop` only): rebuilds and restarts the containers on the VPS, then removes unused images.
   The deployment stops if `/opt/techstore/.env` is missing: create it once on the VPS from `.env.example`.

> **Note**: Ensure the following secrets are set up in your GitHub repository:
> - `VPS_IP`: The IP address of your VPS.
> - `VPS_USER`: The username for the VPS.
> - `SSH_PRIVATE_KEY`: The private SSH key for accessing the VPS.
