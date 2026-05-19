# PDF Digital Signature, Sharing, and Verification Web Application
## Google Antigravity Agent Workspace Specification (Version 2 - Full Stack)

This updated project specification guides the Google Antigravity autonomous AI agent in building a full-stack web application for a Cryptography course. This version expands the previous specification by introducing an interactive frontend web user interface (UI) integrated directly with the secure backend cryptographic services.

---

## 1. Project Core Information & Tech Stack

All components must utilize completely free, permissive open-source licenses (Apache 2.0, MIT, or BSD). No commercial or paid licensing is allowed.

* **Platform Paradigm:** Full-Stack development inside the Google Antigravity IDE.
* **Architecture:** Monolithic Full-Stack Web Application (Server-side rendering for seamless integration).
* **Language & Ecosystem:** Java 17+, Maven.
* **Backend Framework:** Spring Boot 3.x (Spring Web, Spring Data JPA).
* **Frontend Framework:** Thymeleaf (HTML5 template engine) bundled with Bootstrap 5 (via CDN or WebJars) for a clean, responsive, and interactive responsive UI.
* **Cryptographic Provider:** Bouncy Castle Provider (`org.bouncycastle:bcprov-jdk18on` & `bcpkix-jdk18on`) - *MIT License*.
* **PDF Library:** Apache PDFBox (`org.apache.pdfbox:pdfbox`) - *Apache 2.0 License*.
* **Database:** H2 Database (In-Memory) for rapid academic demonstration and persistence.

---

## 2. Interactive Web UI Design (Thymeleaf Views)

The application will expose a browser-accessible web interface containing four main functional views:

### A. Dashboard / Home View (`/` or `/dashboard`)
* **Features:**
    * Displays a responsive data table listing all signed and shared PDF documents.
    * Table columns: Document Name, Signer Identity, Timestamp, Action (Download Button).
    * Clear navigation bar at the top linking to "Key Management", "Sign Document", and "Verify Document".

### B. Key & Certificate Management View (`/keys`)
* **Features:**
    * **Key Generation Box:** A card containing a "Generate New RSA Keypair & X.509 Certificate" button.
    * **Status Box:** Displays the current user's Public Key details and X.509 Distinguished Name (DN) if already generated.
    * **Download Actions:** Buttons to download the generated Public Certificate (`.cer` / PEM format) for manual verification tracking.

### C. Document Signing View (`/share-sign`)
* **Features:**
    * An interactive upload form allowing users to select or drag-and-drop a local `.pdf` file.
    * A dropdown selector to choose the cryptographic identity/certificate to sign with.
    * A "Sign and Publish" button that uploads the file, injects the digital signature backend-side, stores the document metadata, and redirects back to the dashboard with a success notification.

### D. Cryptographic Verification View (`/verify`)
* **Features:**
    * An independent, standalone file upload slot dedicated to checking *any* signed PDF.
    * Upon submission, the page asynchronously or synchronously updates to render a **Cryptographic Validation Report Panel**:
        * **Visual Alerts:** Green badge for "Valid Signature / Document Untouched", Red badge for "Invalid Signature / Corrupted Content".
        * **Details List:** Extracts and shows the Signer's Subject DN, Hash Algorithm used, Signature timestamp, and ByteRange validation confirmation.

---

## 3. Cryptographic Architecture Specifications

The agent must handle cryptographic state management backend-side seamlessly:

* **Key Provisioning:** RSA 2048-bit keys generated alongside an X.509 V3 Certificate signed via `SHA256withRSA`.
* **Signature Insertion:** When a document is uploaded via the Signing View, the `PdfSigningService` must process the input stream using Apache PDFBox, calculate the SHA-256 hash over the target content, encrypt it with the Private Key, inject the `/ByteRange` dictionary into the PDF framework, and output a valid signed PDF structure via an incremental update pipeline.
* **Verification Logic:** The `PdfVerificationService` must extract the PKCS#7 / CMS signature block embedded within the uploaded PDF, reconstruct the covered data stream, decrypt the original hash using the embedded public certificate, and perform an exact equality check against the newly computed SHA-256 hash.

---

## 4. Unified Controller Blueprint

The application will bridge views and API layers within Spring Boot:

### View Controller (`WebViewController.java`)
* `GET /`: Renders `dashboard.html` populated with the database's document registry.
* `GET /keys`: Renders `keys.html` showing key generation tools.
* `GET /share-sign`: Renders `sign.html` showing the document submission form.
* `GET /verify`: Renders `verify.html` housing the validation file slot.

### Data & Action Processing
* `POST /keys/generate`: Triggers Bouncy Castle to compile a new keypair, saves it to the database, and reloads `/keys` with success context.
* `POST /documents/execute-sign`: Accepts the multipart PDF file, runs the PDFBox signing chain, persists the signed file locally/in-memory, creates a `DocumentRecord`, and redirects to `/`.
* `POST /documents/execute-verify`: Processes an uploaded PDF, executes cryptographic parsing, and pushes the generated structural verification report back into the Thymeleaf model context to render results on `verify.html`.
* `GET /documents/download/{id}`: Streams the signed PDF file back to the browser.

---

## 5. Google Antigravity Agent Instructions

Dear Antigravity Agent, please implement this full-stack interactive web system sequentially:

1. **Step 1 - Dependency Setup:** Build a standard `pom.xml` with `spring-boot-starter-thymeleaf`, `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `h2`, `pdfbox`, and Bouncy Castle dependencies.
2. **Step 2 - UI Layout Templates:** Create HTML5 templates in `src/main/resources/templates/` (`dashboard.html`, `keys.html`, `sign.html`, `verify.html`). Use Bootstrap 5 classes to give it an elegant, professional user interface layout.
3. **Step 3 - Core Crypto & Services:** Port the mathematical logic for RSA 2048-bit keypair creation, X.509 synthesis, PDFBox incremental signature embedding, and certificate-driven verification.
4. **Step 4 - Controller Integration:** Bind the forms and file upload inputs from the Thymeleaf templates directly into the Spring controllers, ensuring error handling reflects clearly on the UI pages.

---
*End of Specification File.*