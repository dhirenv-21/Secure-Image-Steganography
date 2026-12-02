# Secure Image Steganography

A browser-based security toolkit that hides **RSA-encrypted messages inside images** using LSB steganography, alongside digital watermarking, the Web Crypto API and an educational RSA implementation. A standalone **Java** program shows the same core ideas on the command line.

![HTML5](https://img.shields.io/badge/HTML5-E34F26?logo=html5&logoColor=white)
![CSS3](https://img.shields.io/badge/CSS3-1572B6?logo=css3&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?logo=javascript&logoColor=black)
![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

<p align="center">
  <img src="docs/screenshots/overview.png" alt="StegoSuite overview page" width="520">
</p>

## Features

| Module | What it does |
| --- | --- |
| **Steganography** | Encrypts a message with a hybrid RSA + AES scheme, then hides the ciphertext in an image's pixel LSBs. Extract and decrypt with the private key. |
| **WebCrypto** | Browser-native RSA-OAEP (2048-bit), AES-256-GCM, hybrid and file encryption, RSA-PSS signatures, SHA-256 and a speed comparison with the educational RSA. |
| **RSA (Edu)** | RSA written from scratch with JavaScript `BigInt` and Miller-Rabin primality testing, to show the maths step by step. |
| **Watermarking** | Stamps ownership text onto an image and downloads it as PNG. |

Everything runs locally in the browser. No server, no uploads. Keys are kept in `sessionStorage` and disappear when the tab closes.

## How the steganography works

```mermaid
flowchart LR
    M[Secret message] --> AES[AES encrypt<br/>random key]
    K[RSA public key] --> RK[RSA encrypt<br/>the AES key]
    AES --> P[JSON payload]
    RK --> P
    P --> L[LSB embed<br/>into PNG pixels]
    I[Cover image] --> L
    L --> S[Stego image]
```

Each payload is written into the least significant bit of the R, G and B channels with this layout:

```
[ "STG1" magic header : 32 bits ][ payload length : 32 bits ][ payload bytes ... ]
```

The magic header lets the extractor reject images that carry no hidden data, and the length field tells it exactly how many bits to read back. Capacity is about `width × height × 3 / 8` bytes.

> Save stego images as **PNG**. JPEG compression changes pixel values and destroys the hidden bits.

## Screenshots

| Encrypt & embed | Extract & decrypt |
| --- | --- |
| ![Encrypting a message and embedding it into an image](docs/screenshots/steganography-embed.png) | ![Extracting and decrypting the hidden message](docs/screenshots/steganography-decrypt.png) |

| Steganography – key generation | WebCrypto module |
| --- | --- |
| ![RSA key generation on the steganography page](docs/screenshots/steganography-keys.png) | ![WebCrypto RSA-OAEP key generation](docs/screenshots/webcrypto.png) |

## Getting started

### Web app

No build step or install needed.

```bash
git clone https://github.com/dhirenv-21/Secure-Image-Steganography.git
```

Open `web/index.html` in a modern browser (Chrome, Edge, Firefox). The steganography, RSA and WebCrypto pages load [crypto-js](https://github.com/brix/crypto-js) from a CDN, so an internet connection is needed for those.

To serve it locally instead:

```bash
cd web
python -m http.server 8000
# then open http://localhost:8000
```

### Java demo

Requires Java 17 or newer. No external libraries.

```bash
cd java
javac SecureStegoProject.java
java SecureStegoProject ../samples/input.png
```

It runs RSA-OAEP and AES-256-GCM round trips, writes `watermarked.png`, hides a message in `stego.png` and reads it back.

## Repository structure

```
.
├── web/                       # Browser app
│   ├── index.html             # Overview
│   ├── steganography.html     # RSA + LSB steganography
│   ├── webcrypto.html         # Web Crypto API tools
│   ├── rsa.html               # Educational BigInt RSA
│   ├── watermark.html         # Image watermarking
│   └── assets/                # JS modules and stylesheet
├── java/SecureStegoProject.java
├── samples/input.png          # Sample cover image
├── docs/
│   ├── screenshots/
│   ├── report.docx            # Project report
│   └── presentation.pptx      # Project presentation
└── LICENSE
```

## Security notes

This is an educational project.

- The **Steganography** and **RSA (Edu)** pages use the hand-written BigInt RSA without padding, plus crypto-js AES. It is meant for learning, not real secrets.
- The **WebCrypto** page uses the browser's audited implementations (RSA-OAEP, AES-GCM, RSA-PSS) and is the one to use for anything sensitive.
- LSB steganography hides the *existence* of a message, but statistical steganalysis can detect it. The encryption is what keeps the content confidential.

## Future work

- AI-based steganalysis detection
- Use WebCrypto for the steganography payload
- Cloud storage integration
- Mobile support

## License

Released under the [MIT License](LICENSE).
