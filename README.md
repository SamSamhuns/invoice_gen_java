# Automatically generate synthetic semi-structured documents (SSDs)

[![tests](https://github.com/SamSamhuns/invoice_gen_java/actions/workflows/main.yml/badge.svg)](https://github.com/SamSamhuns/invoice_gen_java/actions/workflows/main.yml)

Generate semi-structured documents **(invoices, payslips, and receipts)**. This repo is a Java implementation of the two papers mentioned in the acknowledgments.

| Invoice example 1                                                                                                            | Invoice example 2                                                                                                            |
| ---------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| ![Invoice Screenshot 1](https://github.com/SamSamhuns/invoice_gen_java/assets/13418507/6682c39e-8f89-4ec4-89c6-b6cf1f4a1ef7) | ![Invoice Screenshot 2](https://github.com/SamSamhuns/invoice_gen_java/assets/13418507/e1ad91a1-998d-44fc-a5ea-a4ddcdb79bbd) |

<sub>Actual generated examples do not have blurring</sub>

- [Automatically generate synthetic semi-structured documents (SSDs)](#automatically-generate-synthetic-semi-structured-documents-ssds)
  - [Setup](#setup)
    - [Download resources](#download-resources)
    - [Docker (Recommended)](#docker-recommended)
    - [Generating SSDs](#generating-ssds)
    - [Speed and memory](#speed-and-memory)
    - [Local build](#local-build)
      - [Requirements](#requirements)
  - [Running SSD generation](#running-ssd-generation)
    - [Web API Generation](#web-api-generation)
    - [Testing and Generating SSDs](#testing-and-generating-ssds)
      - [Maven Test](#maven-test)
      - [Output validator](#output-validator)
      - [Diversity evaluation (Currently Disabled)](#diversity-evaluation-currently-disabled)
      - [Annotations in the GEDI XML files](#annotations-in-the-gedi-xml-files)
      - [JSON annotations](#json-annotations)
      - [Development Support](#development-support)
    - [Relevant Structure \& Information for Invoice Generation](#relevant-structure--information-for-invoice-generation)
    - [Acknowledgements](#acknowledgements)

## Setup

### Download resources

Download [common.zip](https://drive.google.com/file/d/1swPUBaaiJ6Yvy8ygjR48ZDW1aKhTIljD/view), unzip and place under `src/main/resources` so that the resources are in `src/main/resources/common`

Or download using `gdown` then unzip into the required path.

```shell
pip install gdown  # inside a python virtual or conda environment
gdown 1swPUBaaiJ6Yvy8ygjR48ZDW1aKhTIljD
# Check the download. On macOS, use "shasum -a 256 -c" instead of "sha256sum -c".
echo "3dc90470fba58aa2365f48a3264019536c2011ad005983cd7b6c8e8510ff28f4  common.zip" | sha256sum -c
unzip common.zip -x "__MACOSX/*" -d src/main/resources/
rm common.zip
```

The file has 60,455,176 bytes. If the check fails, the download is not complete or the file on Google Drive changed.

### Docker (Recommended)

Setup docker in the local system. Download the resources above before building, as they are copied into the docker image.

```shell
bash scripts/build_docker.sh
bash scripts/run_docker.sh -p EXPOSED_HTTP_PORT  # optionally set the container name with -n CONTAINER_NAME (default: ssd_gen_cont)
```

The build uses Maven to make the jar. Docker keeps the dependencies in a layer, and uses it again while `pom.xml` does not change. The image has only a Java runtime (`eclipse-temurin:25-jre-alpine`), the jar with the resources in it, the Liberation fonts, libjpeg-turbo and PDFium (see "Speed and memory"). It does not have Maven or the sources. Build the image again after each change of the sources or the resources.

The container does not run as root: `run_docker.sh` gives it the user id and the group id of your user. The container keeps its database in memory. Thus, each start makes a new database: the list of jobs is empty, but the documents in `generated_data/` stay.

If the image has no resources, the app starts, but it logs an error, and each job fails. The health check reports DOWN: <http://localhost:EXPOSED_HTTP_PORT/q/health> gives HTTP 503, and after about 90 seconds `docker ps` shows the container as `unhealthy`. Download the resources, then build the image again.

Re-running `run_docker.sh` replaces any existing container with the same name. The script publishes the port on `127.0.0.1` only. Thus, you can connect to the app from this computer, but not from other computers on the network.

### Generating SSDs

The API will be hosted at <http://localhost:EXPOSED_HTTP_PORT/api/ws/> that can be accessed with a default username: `admin` and password: `admin`.

The default accounts are `admin/admin`, `sheldon/sheldon` and `penny/penny`. Use them only on localhost. The database keeps the passwords as bcrypt hashes. Each user can open only the workspace of that user. This is also true for `admin`.

Generate the desired SSD with the `Generate Content` button (1 to 10000 documents for each job) and refresh the page after a while. The generated documents will appear on the page. The jobs list (`active / total job(s)`) shows the result of each job, with the number of documents that failed. The app deletes the files of a document that failed. Thus, the workspace has only complete documents.

Each job form also has the renderer of the page images: PDFBox (the default) or PDFium. With 1 thread, PDFium is faster. With the default pool of 6 threads, PDFBox is faster. The PDFium images can look different, but the PDF, the XML and the JSON do not change (see "Speed and memory"). If the server cannot load PDFium, the forms show PDFium as not available.

The forms send the parameters `qty` (a whole number from 1 to 10000) and `renderer` (`pdfbox` or `pdfium`) to `POST /api/ws/<id>/jobs` (invoices), `/api/ws/<id>/payslip/jobs` and `/api/ws/<id>/receipt/jobs`, where `<id>` is the number of the workspace (`/api/ws/` sends you to `/api/ws/<id>`). Without `renderer`, the job uses PDFBox. Another value gives HTTP 400 with a short message. If the server cannot load PDFium, `pdfium` also gives HTTP 400. The job keeps its renderer in its parameters. For example:

```shell
curl -u admin:admin -d qty=100 -d renderer=pdfium http://localhost:EXPOSED_HTTP_PORT/api/ws/1/receipt/jobs
```

The file names have the form `<type>[_<layout>]_<number>.<extension>`, for example `invoice_Amazon_12.pdf`, `payslip_3.xml` and `receipt_7.pdf`. The files of one document have the same name before the extension. The numbers continue after the highest number of the same type in the workspace. Thus, a new job does not overwrite the documents of an earlier job.

Invoices and payslips are A4 pages. A receipt is a strip: the PDF has a crop box around the receipt, and the JPG shows only the crop box. The XML page size is the JPG size, and the XML zones are in pixels from the top left corner of the JPG.

The documents are also saved on the host in `generated_data/<username>/` (e.g. `generated_data/admin/`), which is created in the directory `run_docker.sh` is run from. This folder is mounted into the container (at `/data/workspaces`), so the documents persist after the container stops. The files belong to your user. All documents can also be downloaded as a zip from the page with `Download All` > `Format zip`.

Earlier images ran as root. On Linux, the files that they wrote to `generated_data/` belong to root, and the new container cannot write to these folders. Give them to your user with `sudo chown -R "$(id -u):$(id -g)" generated_data`.

### Speed and memory

A job generates its documents at the same time, on a pool of threads. All jobs use the same pool. Each thread generates one document at a time, and each job has a maximum of one document in progress for each thread. Thus, the threads generate the documents of all active jobs in turn. The documents of a job can end in a sequence that is different from their numbers, but the file names do not change.

The heap limits the number of threads before the processors do. An A4 page image of 300 DPI is 35 MB. An invoice in progress keeps about 55 MB of heap live on average, and 70 MB at the peak (measured with jobs of 400 invoices on 1 to 12 threads). A document with one of the largest logos needs up to about 380 MB for a short time. The garbage collector needs much more room than the live data: with 150 MB of heap for each thread, it did full collections. The number of threads is:

```text
threads = min(processors, (maximum heap - 300 MB) / 250 MB), but 1 or more
```

The processors and the maximum heap are the values that the JVM gets (`Runtime.availableProcessors()` and `Runtime.maxMemory()`). With this number, the live heap stays below about 30 % of the maximum heap. In a container, the JVM gets these values from the limits of the container. Without `-Xmx`, the maximum heap is 25 % of the memory. At startup, the log shows the number of threads, for example `Documents are generated on 6 thread(s) (maximum heap 1984 MB, 18 processors)`.

To set the number of threads, use the property `fs.generator.threads` or the environment variable `FS_GENERATOR_THREADS`. `run_docker.sh` gives `FS_GENERATOR_THREADS` to the container when you set it:

```shell
FS_GENERATOR_THREADS=8 bash scripts/run_docker.sh -p EXPOSED_HTTP_PORT
```

For more threads than the formula gives, give the JVM more heap: about 250 MB for each thread.

Each job renders its page images at 300 DPI with the renderer that its form gives (see "Generating SSDs"):

- PDFBox (`renderer=pdfbox`, the default) renders the document in Java.
- PDFium (`renderer=pdfium`) renders the saved PDF file through the Java FFM API. The Docker image has the library: the musl build of [pdfium-binaries](https://github.com/bblanchon/pdfium-binaries), release `chromium/8193` (PDFium 160.0.8193.0), with its licenses in `/usr/share/licenses/pdfium`. On other computers, PDFium is available when the dynamic linker finds `libpdfium.so`, for example in a folder of `LD_LIBRARY_PATH`. PDFium is not thread-safe. Thus, the threads of the pool use PDFium one after the other, and only the JPG encoding is at the same time. For each document in progress, PDFium needs the page image outside the heap (35 MB for an A4 page).

PDFium renders a page in less time than PDFBox, but only one thread at a time can use it. Thus, with 1 thread (`FS_GENERATOR_THREADS=1`), PDFium is faster: an invoice takes about 36 % less time. With the default pool of 6 threads, PDFBox is faster, because its threads render at the same time, and the PDFium threads wait for each other (see the first table below). The PDFium images can look different from the PDFBox images:

- Courier text is thinner: PDFium draws its own Courier, not Liberation Mono. Payslips and receipts use Courier, Helvetica or Times. Their pages with Courier have 18 to 27 % less ink than the PDFBox pages.
- PDFium scales the images of the page (logos, signatures, stamps and barcodes) without smoothing, as PDFBox does when it enlarges an image. Thus, reduced images have harder edges, and small text in strongly reduced logos can become thin and broken. The barcodes stay readable: the output validator reads each barcode of the PDFium images. (With smoothing, PDFium draws a thin frame around rotated stamps and blurs the bars of the barcodes.)
- PDFium also draws its own Helvetica and Times. They are near the PDFBox text: pages with Helvetica have 3 to 8 % more ink, pages with Times up to 4 % less. The fonts that the PDF embeds (the invoices) look the same.

The renderer changes only the JPG. The layout writes the PDF, the XML zones (also the word boxes) and the JSON before the page image, thus they do not depend on the renderer. For the same seeds, the XML and JSON files of the two renderers are the same, and the image has the same size in pixels, also with the crop box of a receipt.

libjpeg-turbo encodes the JPG of both renderers through the Java FFM API when the computer has the library `libturbojpeg.so.0` with the TurboJPEG 3 API (libjpeg-turbo 3.0 or later). The Docker image has it (Alpine package `libturbojpeg`). On other computers, the app uses ImageIO, for example on macOS, and on Ubuntu 24.04, which has libjpeg-turbo 2.1 (the Maven image of the tests). The two encoders use quality 100, 4:2:0 chroma subsampling and 300 DPI, and give the same pixels. libjpeg-turbo encodes an A4 page in about 15 ms, ImageIO in about 95 ms. For each document in progress, libjpeg-turbo needs a copy of the PDFBox page image outside the heap (35 MB for an A4 page) for a short time.

When the app uses the page images for the first time (the first workspace page or the first document), the log tells which renderers and which encoder the app can use:

```text
INFO  [com.ssdgen.generator.documents.PageImage] (executor-thread-1) libjpeg-turbo encodes the page images
INFO  [com.ssdgen.generator.documents.PageImage] (executor-thread-1) PDFBox and PDFium can render the page images
```

Without the libraries, the lines are:

```text
INFO  [com.ssdgen.generator.documents.PageImage] (document-1) ImageIO encodes the page images, because libjpeg-turbo with the TurboJPEG 3 API is not available: Cannot open library: libturbojpeg.so.0
INFO  [com.ssdgen.generator.documents.PageImage] (document-1) Only PDFBox can render the page images, because PDFium is not available: Cannot open library: libpdfium.so
```

Java 24 and later write a warning at the first native call, unless the JVM has the option `--enable-native-access=ALL-UNNAMED`. The manifest of the jar (`java -jar`, also in the Docker image), dev mode (the property `jvm.args` in `pom.xml`) and the tests (the property `argLine` in `pom.xml`) give this option. If you start the app in another way, for example from an IDE, add it to the JVM options.

The two renderers, measured on 2026-12-01 in the Docker image, on Docker Desktop (Apple silicon, a VM with 18 processors and 7.7 GB of memory). libjpeg-turbo encoded the JPGs. The container had no limits: the maximum heap was 1,984 MB, thus 6 threads. No other job used the computer (load average 2 to 4). Each run made the jobs of the two renderers in turn in the same container, after a warm-up job of each type and renderer. The values are the medians of 3 runs, with the range in parentheses:

| Job | 1 thread (`FS_GENERATOR_THREADS=1`), PDFBox | 1 thread, PDFium | 6 threads (default), PDFBox | 6 threads, PDFium |
| --- | --- | --- | --- | --- |
| 400 invoices | 66.6 ms for each invoice (65.9 to 68.3) | 42.4 ms (42.0 to 42.8) | 72.8 per second (71.3 to 80.1) | 64.8 per second (64.2 to 66.0) |
| 200 payslips | 35.3 ms for each payslip (35.2 to 35.4) | 27.4 ms (26.9 to 27.6) | 147 per second (145 to 153) | 115 per second (112 to 119) |
| 600 receipts | 16.7 ms for each receipt (16.0 to 16.7) | 13.7 ms (13.4 to 14.4) | 315 per second (273 to 323) | 215 per second (211 to 215) |

- With 1 thread, PDFium needs less time for each document: 36 % less for an invoice, 22 % less for a payslip and 18 % less for a receipt. With 6 threads, PDFBox makes 12 % more invoices, 28 % more payslips and 46 % more receipts per second than PDFium. A run on the same day with a load average of 6 to 17 gave the same result (PDFBox 51.2 and PDFium 45.4 invoices per second). The PDFium speed on 6 threads changes much with the load of the computer, because the speed of one thread at a time sets it.
- The peak RSS of the JVM was up to 2.0 GB (PDFBox) and 1.0 GB (PDFium) with 1 thread, and up to 2.4 GB and 2.0 GB with 6 threads.

The two encoders (PDFBox renders), measured on 2026-11-30 in the same way. The ImageIO runs used the image of the earlier version, in turn with the libjpeg-turbo runs:

| Job | 1 thread (`FS_GENERATOR_THREADS=1`), libjpeg-turbo | 1 thread, ImageIO | 6 threads (default), libjpeg-turbo | 6 threads, ImageIO |
| --- | --- | --- | --- | --- |
| 400 invoices | 78 ms for each invoice (76 to 92) | 171 ms (164 to 173) | 52.8 per second (51.8 to 55.8) | 31.4 per second (28.9 to 31.7) |
| 100 payslips | 46 ms for each payslip (46 to 54) | 139 ms (130 to 142) | 95.5 per second (82.9 to 101.4) | 43.0 per second (37.1 to 44.3) |
| 200 receipts | 22 ms for each receipt (21 to 24) | 58 ms (56 to 63) | 150 per second (100 to 201) | 88.5 per second (87.2 to 93.1) |

- The peak RSS of the JVM was up to 2.0 GB with 1 thread and 2.4 GB with 6 threads (ImageIO: 1.1 GB and 2.3 GB). The RSS is the committed heap plus about 0.3 GB. With libjpeg-turbo, the documents end sooner, thus the garbage collector lets the heap grow more.
- In runs at the same time, 8 and 11 threads were up to 30 % faster than 6 threads, but the garbage collector then did full collections (measured with ImageIO).

### Local build

#### Requirements

- `Java Development Kit 25`
- `Maven 3.9`, or the Maven wrapper in this repository (`./mvnw` in place of `mvn`), which downloads Maven 3.9.16

Tested with JDK 25 (Temurin) and Maven 3.9.16 on Linux, in the Maven image `maven:3.9-eclipse-temurin-25` (the build stage of the Docker image above). Recommended to install from archived `tar.gz` files available from <https://www.oracle.com/java/technologies/java-se-glance.html> for JDK files and <https://maven.apache.org/download.cgi> for Maven.

Add the following the bash or the current editor profile/rc files.

```shell
# add java paths
export JAVA_HOME="/Users/jdk-25.jdk/Contents/Home"
export PATH="$PATH:$JAVA_HOME/bin"
# add apache maven paths
export M2_HOME="/Users/apache-maven-3.9.16"
export PATH="$PATH:${M2_HOME}/bin"
```

## Running SSD generation

### Web API Generation

Generate these documents via the API web interface by launching:

```shell
mvn quarkus:dev -Dmaven.test.skip=true
```

`-Dmaven.test.skip=true` keeps dev mode from compiling the test sources: it ignores the test exclusions in `pom.xml`, and the excluded launchers don't compile. Dev mode starts the JVM with the arguments in the property `jvm.args` of `pom.xml` (`--enable-native-access=ALL-UNNAMED`, see "Speed and memory"). `-Djvm.args=...` replaces them, thus add this option when you set other JVM arguments.

Without a local JDK, run dev mode in the Maven image. In a container, the app must listen on all interfaces:

```shell
docker run --rm -it -p 127.0.0.1:9080:9080 -v "$PWD":/src -v ssdgen-m2:/root/.m2 -w /src maven:3.9-eclipse-temurin-25 mvn quarkus:dev -Dmaven.test.skip=true -Dquarkus.http.host=0.0.0.0
```

The packaged jar runs without Maven: `mvn package -Dmaven.test.skip=true`, then `java -jar target/quarkus-app/quarkus-run.jar`. The app listens on `127.0.0.1` only. Thus, other computers on the network cannot connect to it.

Local runs keep the database (users and job history) in `~/.deeptech/db/generator.mv.db`. This location is not in the folder of the workspaces (`~/.deeptech/generator/workspaces`). Earlier versions used the file `~/.deeptech/generator/db.mv.db`. The application does not use that file now, and you can delete it. The Docker image is not affected, because it keeps its database in memory.

The API will be hosted at <http://localhost:9080/api/ws/> which can be accessed with a default username: `admin` and password: `admin`.

### Testing and Generating SSDs

#### Maven Test

To run all the tests with Maven and generate example SSDs.

```shell
mvn test
```

`mvn test` also runs the tests of the web API (the `@QuarkusTest` classes in `src/test/java/com/ssdgen/generator`). These tests start the app with a database in memory and a workspace folder in `target/test-home`.

The tests of libjpeg-turbo and PDFium run only where the computer has the library, for example in the Maven image `maven:3.9-eclipse-temurin-25-alpine` with the Alpine packages `libturbojpeg` and `font-liberation` and the PDFium library of the Dockerfile in `/usr/local/lib`. Elsewhere, JUnit skips them. The test that a server without PDFium refuses `renderer=pdfium` runs only where the computer does not have PDFium.

To run tests for a particular test file inside `src/test/java/com/ssdgen/generator/documents` and generate the desired number of SSDs:

```shell
mvn test -Dtest=TestAmazonLayout
mvn test -Dntests=2  # Only run two tests and generate two examples for each layout
mvn test -Dtest=TestAmazonLayout -Dntests=2  # generate two examples for Amazon Layout
```

#### Output validator

`OutputValidatorTest` checks generated documents with the rules of items TEST-1, TEST-4, TEST-6 and TEST-7 in `TODO.md`. The rules check the files, the image size, the XML zones, the gaps between words, the words on the lines of the PDF (stroked lines, and thin filled lines such as frames), the JSON text, the amounts, the tags, the dates and the barcodes. `mvn test` and `mvn verify` generate 12 invoices, 6 payslips and 6 receipts with fixed seeds in `target/validator` and validate them. Each run validates the same documents.

A large random batch finds more bugs. To validate a directory, for example the output of a Docker run, give the directory in `validate.dir`:

```shell
mvn test -Dtest='OutputValidatorTest#directoryPassesTheEnforcedRules' -Dvalidate.dir=generated_data/admin
```

The test prints a report with each rule, its status and its violations. `OutputValidator.Rule` has the status of each rule for each document type:

- `enforced`: a violation fails the test.
- A `TODO.md` item: the rule finds a known bug. The report shows the violations, but the test does not fail. When you fix the item, change the status to `enforced`.

#### Diversity evaluation (Currently Disabled)

We can evaluate the diversity of the locally generated SSD datasets using 4 metrics:

```yaml
Alignment, overlapping, SCR_score, and SELF-BLEU:
    TestDiversityLaunch
```

#### Annotations in the GEDI XML files

The XML file of an invoice, a payslip or a receipt has a zone for each word (`gedi_type="ocrx_word"`) and for each image (`gedi_type="ocr_carea"`). The `correctclass` attribute of a word zone is the tag of the word. [EntityTag](src/main/java/com/ssdgen/generator/documents/element/EntityTag.java) has all the tags (`TODO.md` items ANN-3 and ANN-4).

- A tag marks the words of a value. Each place that shows the value gives its words the tag, for example the seller name in the header and on the signature line.
- Labels, headings and fixed text are `undefined`, for example "Invoice No:", "Bill To", the footer labels of a table and the footnotes.
- When one text shows a label and a value, for example "Invoice No: 123", only the value words get the tag.
- Punctuation next to a value does not change the tag of the word, for example "12.50,". A word with letters or digits of a value and of other text is `undefined`, for example a website in a URL path.
- A currency code next to an amount ("12.50 AED") or in a text such as "All prices are in AED" is `CUR`. The amount has the tag of the amount.
- All the words of a table header cell get the class of the column, `<column>Header`. A table item cell gets `<column>Item`. A table footer value gets the tag of the total, for example `TTX` under the `Tax` column.
- An image zone has `correctclass="img"` and the name `logo`, `signature`, `stamp` or `barcode:<13 digits>`.
- Each JSON key has one tag in a document type. The payslip uses some invoice keys with payslip tags, for example `invoice.invoice_date` with `PD`. Validator rule 6 checks the tags, the image names, and that each JSON value is in the words with the tag of its key.

| Tag | Value | Documents | JSON key |
|---|---|---|---|
| `TITLE` | Document title, for example "Tax Invoice" | invoice, payslip, receipt | `title` |
| `IN` | Document number: invoice number, receipt number | invoice, receipt | `invoice.invoice_id` |
| `IDATE` | Document date: invoice date, receipt date | invoice, receipt | `invoice.invoice_date` |
| `DDATE` | Due date | invoice | `invoice.invoice_due_date` |
| `ODATE` | Order date | invoice | – |
| `SHDATE` | Shipping date | invoice | – |
| `ONUM` | Order number | invoice, receipt | `invoice.invoice_order_id` |
| `CNUM` | Client number | invoice, receipt | – |
| `PMODE` | Payment mode, for example "Credit Card" | invoice | – |
| `PTERM` | Payment terms, for example "Net 30 days" | invoice | `invoice.payment_term` |
| `CUR` | Currency code | invoice, receipt | `total.currency` |
| `SN` | Seller, company or employer name | invoice, payslip, receipt | `vendor.vendor_name` |
| `SA` | Seller address | invoice, payslip, receipt | `vendor.vendor_addr`; the ZIP code is also `vendor.vendor_po_box` |
| `SVAT` | Seller VAT or TRN number | invoice, payslip, receipt | `vendor.vendor_trn` |
| `SCID` | Seller company id (SIREN), FR only | invoice, payslip | – |
| `SSIRET` | Seller SIRET, FR only | invoice, payslip, receipt | – |
| `STOA` | Seller TOA/APE (NAF) code, FR only | invoice, payslip, receipt | – |
| `SRCS` | Seller RCS number, FR only | invoice, payslip | – |
| `SWEB` | Seller website | invoice | – |
| `SEMAIL` | Seller email address | invoice | – |
| `SCN` | Seller phone number | invoice, receipt | – |
| `SFAX` | Seller fax number | invoice, receipt | – |
| `BN` | Billing name | invoice | `billto.customer_name` |
| `BA` | Billing address | invoice | `billto.customer_addr`; the ZIP code is also `billto.customer_po_box` |
| `BCN` | Billing phone number | invoice | – |
| `BFAX` | Billing fax number | invoice | – |
| `BVAT` | Billing VAT or TRN number | invoice | `billto.customer_trn` |
| `SHN` | Shipping name | invoice | `shipto.shipto_name` |
| `SHA` | Shipping address | invoice | `shipto.shipto_addr`; the ZIP code is also `shipto.shipto_po_box` |
| `SHCN` | Shipping phone number | invoice | – |
| `SHFAX` | Shipping fax number | invoice | – |
| `PBN` | Bank name | invoice | `paymentto.bank_name` |
| `PAName` | Account name | invoice | `paymentto.account_name` |
| `PANum` | Account number | invoice | `paymentto.account_number` |
| `PBName` | Branch name | invoice | `paymentto.branch_address` |
| `PBNum` | IBAN | invoice | `paymentto.iban_number` |
| `PRNum` | Routing number | invoice | `paymentto.routing_number` |
| `PSNum` | SWIFT (BIC) code | invoice | `paymentto.swift_code` |
| `TWTX` | Total without tax (subtotal) | invoice, receipt | `total.subtotal_price` |
| `TD` | Total discount | invoice, receipt | `total.discount_price` |
| `TDR` | Total discount rate | invoice | `total.discount_rate` |
| `TTX` | Total tax; the income tax on a payslip | invoice, payslip, receipt | `total.tax_price` |
| `TXR` | Total tax rate; the income tax rate on a payslip | invoice, payslip | `total.tax_rate` |
| `TA` | Amount to pay; the rounded total on a receipt that shows a rounding | invoice, receipt | `total.total_price` |
| `TRND` | Rounding adjustment of a receipt | receipt | `total.rounding_price` |
| `SNO` | Product EAN in the Cdiscount eco-participation table | invoice | – |
| `EN` | Employee name | payslip | `employee.employee_name` |
| `EA` | Employee address | payslip | `employee.employee_addr` |
| `EC` | Employee code | payslip | `employee.employee_code` |
| `ERN` | Registration number | payslip | `employee.registration_number` |
| `SSN` | Social security number | payslip | `employee.social_security_number` |
| `EEM` | Employment (job) | payslip | `employee.job` |
| `QE` | Qualification, as the page shows it | payslip | – |
| `CLE` | Classification | payslip | `employee.classification` |
| `COE` | Coefficient | payslip | `employee.coefficient` |
| `DS` | Start date | payslip | `employee.entry_date` |
| `SD` | Seniority date | payslip | `employee.seniority_date` |
| `BS` | Monthly base salary | payslip | `employee.monthly_salary` |
| `RS` | Reference salary: the lowest monthly salary of the coefficient | payslip | `employee.reference_salary` |
| `HR` | Hourly rate of the base salary | payslip | `employee.hourly_rate` |
| `MH` | Monthly hours of the base salary | payslip | `employee.monthly_hours` |
| `PP` | Pay period | payslip | `payslip.pay_period` |
| `PPS` | First day of the pay period | payslip | `payslip.period_start` |
| `PPE` | Last day of the pay period | payslip | `payslip.period_end` |
| `PD` | Payment date | payslip | `invoice.invoice_date` |
| `NSI` | Net taxable salary | payslip | `payslip.net_taxable` |
| `NSB` | Net salary before income tax | payslip | `total.subtotal_price` |
| `NS` | Net salary to pay | payslip | `total.total_price` |
| `LD` | Paid-leave days acquired in the year N-1 | payslip | – |
| `CCN` | Collective agreement | payslip | `payslip.collective_agreement` |
| `undefined` | All other words | invoice, payslip, receipt | – |

Table classes (`<column>Header` and `<column>Item`):

| Table | Column and JSON key of the item cells |
|---|---|
| Product table (invoices) | `SN` (`items[].serial_number`), `Qty` (`items[].quantity`), `ItemCode` (`items[].item_code`), `Item` (`items[].description`), `ItemRate` (`items[].unit_price`), `Disc` (`items[].discount`), `DiscRate` (`items[].discount_rate`), `Tax` (`items[].tax`), `TaxRate` (`items[].tax_rate`), `SubTotal` (`items[].sub_total`), `Total` (`items[].total`) |
| Receipt product table | The product table columns `Item`, `Qty`, `ItemRate` and `SubTotal`, with the same JSON keys |
| Payslip salary table | `Element` (`salary_lines[].code`), `Rubrique` (`salary_lines[].heading`), `Base` (`salary_lines[].base`), `TxSalarial` (`salary_lines[].salary_rate`), `CtSalarial` (`salary_lines[].employee_amount`), `TxPatrnl` (`salary_lines[].employer_rate`), `CotPatrnl` (`salary_lines[].employer_amount`) |

The footer value of a product table column gets the tag of its total: `ItemRate` and `SubTotal` get `TWTX`, `Disc` gets `TD`, `DiscRate` gets `TDR`, `Tax` gets `TTX`, `TaxRate` gets `TXR` and `Total` gets `TA`. The receipt GST summary table is `undefined`.

#### JSON annotations

Invoices, payslips and receipts also have a JSON file with the key values of the document. Each value in the JSON file must be text that the page shows. Validator rule 4 checks this. Each key has a tag in the XML file (see "Annotations in the GEDI XML files"), and validator rule 6 checks that the JSON value is in the words with that tag.

- Invoices: `InvoiceAnnotModel` makes the file. [sample_invoice_annotation.json](src/main/resources/invoices/sample_invoice_annotation.json) describes the fields. An amount has the number only, and `total.currency` has the currency. An address has the parts and the separators of the page, in the order of the page.
- Payslips: `PayslipAnnotModel` makes the file. [sample_payslip_annotation.json](src/main/resources/payslips/sample_payslip_annotation.json) describes the fields. The fields that invoices also have use the invoice keys: `title`, `invoice.invoice_date` (the payment date), `vendor` (the employer) and `total` (`subtotal_price` is the net pay before income tax, `tax_rate` and `tax_price` are the income tax, and `total_price` is the net pay). The other fields have payslip keys: `employee`, `payslip` (the pay period, the collective agreement and the taxable net pay) and `salary_lines` (one object for each line of the salary table). The salary table shows each value with two decimals. Each amount of a line is rounded one time to the cent, and each total is the sum of the amounts that the page shows (validator rule 5).
- Receipts: `ReceiptAnnotModel` makes the file. [sample_receipt_annotation.json](src/main/resources/receipts/sample_receipt_annotation.json) describes the fields. A receipt field that is also an invoice field has the key and the structure of the invoice JSON: `title`, `invoice` (`invoice_id`, `invoice_date`, `invoice_order_id`), `vendor` (`vendor_name`, `vendor_addr`, `vendor_trn`), `items` (`description`, `quantity`, `unit_price`, `sub_total`) and `total` (`subtotal_price`, `tax_price`, `discount_price`, `total_price`, `currency`). An amount has the number only, and `total.currency` has the currency. Only receipts have `total.rounding_price`, the rounding adjustment. `total.total_price` is the amount to pay. It is `subtotal_price` + `tax_price` - `discount_price` - `rounding_price` (validator rule 5). The JSON has a key only when the receipt shows its value.

The payslip amounts are numbers without a currency, because a payslip shows no currency.

`scripts/utility/convert_2_donut_fmt.py` makes Donut training data (`metadata.jsonl`) from the JSON and JPG files of a directory. To use only one document type, give `--doc_type invoice`, `--doc_type payslip` or `--doc_type receipt`.

The Python utilities in `scripts/utility` need the packages of `scripts/utility/requirements.txt` (`pip install -r scripts/utility/requirements.txt`). `ruff.toml` has the settings of `ruff` for them.

#### Development Support

Generating your own invoices and other SSDs with custom data.

- Invoice
  - [Currency, Country, Language](src/main/java/com/ssdgen/generator/documents/data/generator/GenerationContext.java)
  - [Country Addresses](src/main/java/com/ssdgen/generator/documents/data/model/Address.java)
        -   Address CSV files acquired from <https://results.openaddresses.io/>
    - [Client Info: Bill To, Ship To](src/main/java/com/ssdgen/generator/documents/data/model/Client.java)
    - [Company Info](src/main/java/com/ssdgen/generator/documents/data/model/Company.java)
      - Required Fields for company info CSV file
            - `name`: Sign or name of the operation
            - `address_l1`: Address line 1
            - `address_l2`: Address line 2
            - `postal_code`
            - `city` Town/Municipality where the establishment
            - `country`: Country of the establishment
        - `companies_ar.csv` and `companies_us.csv` generated from [7-million Company Dataset](https://www.kaggle.com/datasets/peopledatalabssf/free-7-million-company-dataset). Postcodes were randomly generated from the `Faker` library
        - [The French Companies Sirene Dataset](https://www.sirene.fr/static-resources/doc/dessin_L2_description_complete.pdf?version=1.33.25) csv format requires the same fields as above but named `ENSEIGNE`, `L4_NORMALISEE`, `L5_NORMALISEE`, `CODPOS`, `LIBCOM`, `L7_NORMALISEE`,
    - [Contact Info: Telephone, Fax](src/main/java/com/ssdgen/generator/documents/data/model/ContactNumber.java)
      - The Fields must be present in the Company Info CSV file
    - [ID Num Info: Tax Num](src/main/java/com/ssdgen/generator/documents/data/model/IDNumbers.java)
    - [Invoice Dates](src/main/java/com/ssdgen/generator/documents/data/model/InvoiceDate.java)
    - [Invoice Numbers: Client, Invoice Num](src/main/java/com/ssdgen/generator/documents/data/model/InvoiceNumber.java)
    - [Logo Generation](src/main/java/com/ssdgen/generator/documents/data/model/Logo.java)
      - JSON file
    - [Product Item Fields](src/main/java/com/ssdgen/generator/documents/data/model/ProductContainer.java)
    - 1st Signatures dataset from [Kaggle](https://www.kaggle.com/datasets/divyanshrai/handwritten-signatures)
    - 2nd Signatures dataset from [IEEE dataport](https://ieee-dataport.org/open-access/multi-script-handwritten-signature-roman-devanagari)

- Payslip Specific
  - [Payment Info](src/main/java/com/ssdgen/generator/documents/data/model/PaymentInfo.java)

- Receipt Specific
  - [Product Receipt Fields](src/main/java/com/ssdgen/generator/documents/data/model/ProductReceiptContainer.java)
  - [Receipt Date](src/main/java/com/ssdgen/generator/documents/data/model/ReceiptDate.java)

### Relevant Structure & Information for Invoice Generation

`Note: Files related to receipt and payslips are ignored`

Under `src/main/java/com/ssdgen/generator`

```yaml
      ├── api
      │   └── WorkspaceResource.java     # Set Web API endpoints i.e. generate, delete or download SSDs
      ├── documents
      │   ├── InvoiceGenerator.java      # Invoice SSD entry point, build invoice layout, save XML, save JSON, save image
      │   ├── common
      │   │   └── VerifCharEncoding.java (Removes the chars that WinAnsi encoding or the font cannot show)
      │   ├── data (Data classes to populate the layouts)
      │   │   ├── generator              # Context of each document: Country, Language, Locale, Currency, seeded Random, time, XML zone ids
      │   │   ├── helper                 # Utility classes
      │   │   └── model                  # Contains data classes for populating layouts
      │   │       ├── Address.java               # Stores address line1, line2, line3, zip, city & country
      │   │       ├── Client.java                # Stores client Bill+Ship name, head, address & IDNumbers (TIN, TRN, VAT Number)
      │   │       ├── Company.java               # Stores company name, Address, ContactNumber, idNumbers, Logo, Signature
      │   │       ├── ContactNumber.java         # Stores phone & fax label and regex values
      │   │       ├── IDNumbers.java             # Stores VAT/TRN/TIN labels and values along with French siret and TOA ids
      │   │       ├── InvoiceAnnotModel.java     # Class to store annotations for invoices
      │   │       ├── InvoiceDate.java           # Invoice date, Order date, Ship date, Payment date, and Payment Due date along with heads
      │   │       ├── InvoiceModel.java          # High-level container for invoices
      │   │       ├── InvoiceNumber.java         # Invoice number, Order number & Client number along with heads
      │   │       ├── Logo.java                  # Stores logo for each Company in the resources
      │   │       ├── Model.java                 # Stores the generation context, language, locale, payment info, company, client, product container
      │   │       ├── PaymentInfo.java           # Payment term, type, bank details, account name, and number
      │   │       ├── Product.java               # Stores one Product item Quantity, Code, Price, Discount, Tax
      │   │       ├── ProductContainer.java      # Stores Table header labels: vat, disc & total labels
      │   │       ├── Signature.java             # Stores signatures
      │   │       ├── Stamp.java                 # Stores stamp that aligns with existing companies
      │   ├── element                    # Drawing, structure & layout class elements
      │   │   ├── BoundingBox.java               # base bounding box element with xmin, ymin, xmax, ymax
      │   │   ├── ElementBox.java                # Abstract class that is extended by all other layout elements
      │   │   ├── HAlign.java                    # HAlign LEFT, CENTER, RIGHT enums
      │   │   ├── Padding.java                   # Padding element
      │   │   ├── VAlign.java                    # VAlign TOP, CENTER, BOTTOM enums
      │   │   ├── border
      │   │   │   └── BorderBox.java     # rectangle box with border stroke and fill colors
      │   │   ├── container
      │   │   │   ├── HorizontalContainer.java   # horizontal container which can add other SimpleTextBox, ImageBox elements
      │   │   │   ├── LayeredContainer.java
      │   │   │   └── VerticalContainer.java     # vertical container which can add other SimpleTextBox, ImageBox elements
      │   │   ├── footer
      │   │   │   ├── FootCompanyBox.java        # contains company name, address and information to be displayed at page bottom
      │   │   │   ├── StampBox.java              # Contains the company logo stamp ImageBox higher level API
      │   │   ├── head
      │   │   │   ├── BillingInfoBox.java        # Contains client/buyer Billing name and address
      │   │   │   ├── ShippingInfoBox.java       # Contains client/buyer shipping name and address
      │   │   │   └── VendorInfoBox.java         # Contains vendor/seller name and address
      │   │   ├── image
      │   │   │   └── ImageBox.java              # Wraps stream drawImage but allows for top left xmin,ymin anchoring
      │   │   ├── line
      │   │   │   ├── HorizontalLineBox.java     # Horizontal line
      │   │   │   └── VerticalLineBox.java       # Vertical line
      │   │   ├── payment
      │   │   │   └── PaymentInfoBox.java        # Contains client payment name, address, & bank details
      │   │   ├── product
      │   │   │   ├── ProductTableBox.java       # Contains item table header permutations
      │   │   ├── table
      │   │   │   └── TableRowBox.java           # Primary element box for table rows, needs a float array for column widths
      │   │   └── textbox
      │   │       └── SimpleTextBox.java         # Base text box for writing and displaying any text
      │   └── layout                             # Specific Layouts
      │       ├── amazon (DONE)
      │       ├── bdmobilier (DONE)
      │       ├── cdiscount (DONE)
      │       ├── darty (DONE)
      │       ├── ldlc (DONE)
      │       ├── macomp (DONE)
      │       ├── materielnet (DONE)
      │       ├── naturedecouvertes (DONE)
      ├── job                             # For handling API jobs
      │   ├── JobManager.java
      │   ├── entity
      │   │   └── Job.java                      # Job class
      │   └── handler
      │       ├── InvoiceGenerationHandler.java # Actual invoice generation file for java quarkus web API
      │       ├── JobHandler.java
      └── workspace
          ├── WorkspaceManager.java             # API functions for load, purge, bootstrap & deletePath
          └── entity                            # Base classes for java quarkus web API
```

### Acknowledgements

- Original facogen repo <https://github.com/fairandsmart/facogen>. Re-initialized to remove tracking of large resources.
- Belhadj, D., Belaïd, Y., & Belaïd, A. (2021, September). Automatic Generation of Semi-structured Documents. In International Conference on Document Analysis and Recognition (pp. 191-205). Springer, Cham.
- Blanchard, J., Belaïd, Y., & Belaïd, A. (2019, September). Automatic generation of custom corpora for invoice analysis and recognition. In 2019 International Conference on Document Analysis and Recognition Workshops (ICDARW). IEEE.
- Xavier Lefevre <xavier.lefevre@fairandsmart.com> / FairAndSmart
- Nicolas Rueff <nicolas.rueff@fairandsmart.com> / FairAndSmart
- Alan Balbo <alan.balbo@fairandsmart.com> / FairAndSmart
- Frederic Pierre <frederic.pierre@fairandsmart.com> / FairAndSmart
- Victor Guillaume <victor.guillaume@fairandsmart.com> / FairAndSmart
- Jérôme Blanchard <jerome.blanchard@fairandsmart.com> / FairAndSmart
- Aurore Hubert <aurore.hubert@fairandsmart.com> / FairAndSmart
- Kevin Meszczynski <kevin.meszczynski@fairandsmart.com> / FairAndSmart
