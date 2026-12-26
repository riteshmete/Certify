# Certify - Bulk Certificate Generator

**Certify** is a web application that creates hundreds of certificates from one template image and a CSV list of names. Each certificate can carry a QR code that anyone can scan to check that it is genuine.

Built with **Java 21**, **Spring Boot**, **Thymeleaf** and **MySQL**.

**Live demo:** https://certify-3umu.onrender.com

> The demo runs on a free server that sleeps when nobody is using it, so the first page can take a minute or two to open.

---

## Key Features

- **QR Code Verification**: Optionally add a QR code and a unique ID to each certificate. Scanning it opens a page that shows "Genuine certificate" with the name and issue date, or "Not found".
- **Movable QR Code**: Drag the QR code to any place on the preview and choose its size with a slider.
- **Visual Positioning**: Click on the template preview to choose where the names appear, with guides that help to centre them.
- **Fonts, Styles and Colours**: Choose from 15 fonts, with bold, italic, any text colour and sizes from 1 to 200.
- **Marathi and Hindi Names**: The page switches to *Noto Sans Devanagari* automatically when the CSV has Marathi or Hindi names. Mixed names such as "Ritesh (रितेश)" also work.
- **Reliable CSV Reading**: Handles Excel files, accented letters, and names with commas or quotes. Up to 500 names per request.
- **ZIP Download**: All certificates are downloaded together as PNG images in `certificates.zip`. Repeated names get separate files.

---

## How It Works

1. **Upload the template**: a `JPG`, `PNG`, `GIF` or `BMP` image, up to 10 MB.
2. **Upload the CSV**: the names must be in the first column.
3. **Set the name**: click on the preview to place it, then choose the font, size and colour.
4. **Add a QR code** *(optional)*: tick the box, drag the QR code into place and choose its size.
5. **Generate**: the browser downloads `certificates.zip`.

### How verification works

```
Certificate is generated
   -> a unique 8-character ID is created
   -> the ID, name and issue date are saved in MySQL
   -> the link {SITE_URL}/verify/{ID} is put in the QR code

QR code is scanned
   -> /verify/{ID} looks up the ID in MySQL
   -> the page shows "Genuine certificate" or "Not found"
```

---

## CSV Format

The first row is the header and is skipped. Names are read from the **first column**, and empty rows are ignored.

```csv
Name
John Doe
Jane Smith
"Mete, Ritesh"
```

Sample files are in the [`test-data`](test-data) folder.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 |
| **Framework** | Spring Boot 4.1.0 (Web MVC) |
| **Database** | MySQL with Spring Data JPA (Hibernate) |
| **Page Templates** | Thymeleaf, CSS and plain JavaScript |
| **Image Drawing** | Java 2D (`Graphics2D`, `BufferedImage`, `ImageIO`) |
| **QR Codes** | ZXing 3.5.3 |
| **CSV Reading** | Apache Commons CSV 1.14.1 |
| **Tests** | JUnit 5, with an H2 in-memory database |
| **Build and Deployment** | Maven, Docker, Render, TiDB Cloud (MySQL-compatible) |

---

## Project Structure

```
├── README.md
├── test-data/                              # Sample CSV files
└── Certify/
    ├── Dockerfile
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/in/ac/project/certify/
        │   │   ├── CertifyApplication.java           # Starts the application
        │   │   ├── controller/
        │   │   │   ├── CertificateController.java    # Form page and ZIP download
        │   │   │   └── VerifyController.java         # Verify page
        │   │   ├── model/
        │   │   │   ├── CertificateContainer.java     # Values sent by the form
        │   │   │   └── IssuedCertificate.java        # One saved certificate (database table)
        │   │   ├── repository/
        │   │   │   └── IssuedCertificateRepository.java
        │   │   ├── service/
        │   │   │   ├── CertificateService.java       # Main flow: read, draw, zip, save
        │   │   │   ├── FontService.java              # Loads fonts and draws names
        │   │   │   └── QrCodeService.java            # Creates and draws QR codes
        │   │   └── util/
        │   │       ├── CsvReader.java                # Reads names from the CSV
        │   │       └── FileValidator.java            # Checks uploaded files
        │   └── resources/
        │       ├── application.properties
        │       ├── fonts/
        │       ├── static/css/style.css
        │       └── templates/                        # Form, verify and error pages
        └── test/                                     # Automated tests
```

---

## Configuration

The settings are read from environment variables, so no password is stored in the code.

| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `DB_USERNAME` | Yes | - | MySQL username |
| `DB_PASSWORD` | Yes | - | MySQL password |
| `DB_URL` | No | `jdbc:mysql://localhost:3306/certify?createDatabaseIfNotExist=true` | Database address |
| `SITE_URL` | No | `http://localhost:8080` | Public address of the site, without a `/` at the end. It is printed inside every QR code. |
| `PORT` | No | `8080` | Port the application runs on |

The database table is created automatically when the application starts.

---

## Run Locally

You need **Java 21** and a running **MySQL** server. Maven is not needed, because the project includes the Maven wrapper.

**1. Clone the project**

```bash
git clone https://github.com/riteshmete/Certify.git
cd Certify/Certify
```

**2. Set the database login and start the application**

Windows PowerShell:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-password"
.\mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
export DB_USERNAME=root
export DB_PASSWORD=your-password
./mvnw spring-boot:run
```

**3. Open** http://localhost:8080

### Run the tests

The tests use an in-memory database, so MySQL is not needed.

```bash
./mvnw test
```

---

## Run with Docker

Run these commands in the inner `Certify` folder, which contains the `Dockerfile`:

```bash
docker build -t certify-app .

docker run -d -p 8080:8080 --name certify \
  -e DB_URL="jdbc:mysql://YOUR-DB-HOST:3306/certify?createDatabaseIfNotExist=true" \
  -e DB_USERNAME=your-username \
  -e DB_PASSWORD=your-password \
  -e SITE_URL=http://localhost:8080 \
  certify-app
```

Inside a container, `localhost` means the container itself. To use MySQL on your own computer with Docker Desktop, set the host to `host.docker.internal`.

---

## Current Limitation

There is no login yet, so anyone who can open the site can create certificates. A login for the form page could be added with Spring Security.
