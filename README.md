# Helpdesk — система технічної підтримки

Веб-застосунок для управління тикетами технічної підтримки.  
Стек: **Java 17 · Spring Boot 3 · PostgreSQL 16 · Docker Compose**

---

## Що потрібно для запуску

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (включає Docker і Docker Compose)
- Більше нічого — Java та Maven встановлювати **не потрібно**

---

## Запуск за 3 кроки

### 1. Розпакуйте архів

Розпакуйте `helpdesk.zip` у будь-яку папку.

### 2. Створіть файл `.env`

У папці проекту є файл `.env.example` — скопіюйте його та назвіть `.env`:

**macOS / Linux (термінал):**
```bash
cp .env.example .env
```

**Windows (командний рядок):**
```cmd
copy .env.example .env
```

Відкрийте `.env` у будь-якому текстовому редакторі та заповніть:

```env
SERVER_PORT=8080

DB_NAME=helpdesk
DB_USERNAME=helpdesk
DB_PASSWORD=будь-який-пароль

JWT_SECRET=будь-який-рядок-мінімум-32-символи-латиницею
```

> `JWT_SECRET` — довільний рядок (мінімум 32 символи латиниці), наприклад:  
> `mySecretKeyForHelpdeskApp2026XYZ`

### 3. Запустіть

У терміналі (або PowerShell) у папці проекту:

```bash
docker compose up --build
```

Перший запуск займе **3–5 хвилин** (Docker завантажує образи та компілює код).

Коли у консолі з'явиться рядок:
```
Started HelpdeskApplication in ... seconds
```
застосунок готовий.

---

## Відкрийте у браузері

| URL | Опис |
|-----|------|
| http://localhost:8080 | Головна сторінка |
| http://localhost:8080/login | Вхід |
| http://localhost:8080/register | Реєстрація |
| http://localhost:8080/dashboard | Список тикетів |
| http://localhost:8080/swagger-ui/index.html | REST API документація |

---

## Готовий акаунт адміністратора

При першому запуску автоматично створюється:

| Поле | Значення |
|------|----------|
| Email | `admin@gmail.com` |
| Пароль | `Password` |
| Роль | ADMIN |

---

## Ролі користувачів

| Роль | Можливості |
|------|-----------|
| **USER** | Створення та перегляд власних тикетів, коментування |
| **AGENT** | Усі тикети, зміна статусу/пріоритету, призначення |
| **MANAGER** | Усі права AGENT |
| **ADMIN** | Усе вище + управління користувачами (`/admin/users`) |

Роль можна змінити у панелі адміна: http://localhost:8080/admin/users

---

## Зупинка

```bash
docker compose down
```

Щоб також видалити базу даних:
```bash
docker compose down -v
```

---

## Типові проблеми

**Порт 8080 зайнятий** — змініть у `.env`:
```env
SERVER_PORT=9090
```

**Порт 5432 зайнятий** — зупиніть локальний PostgreSQL або змініть порт у `docker-compose.yml`.

**Docker не запущений** — відкрийте Docker Desktop і дочекайтесь, поки значок стане активним.
