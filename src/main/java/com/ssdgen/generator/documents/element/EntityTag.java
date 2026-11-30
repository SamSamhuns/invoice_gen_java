package com.ssdgen.generator.documents.element;

/**
 * The tags of the words in the XML file (TODO.md ANN-3 and ANN-4). The name of each constant is the tag in the
 * correctclass attribute. The README section "Annotations in the GEDI XML files" lists the tags with their JSON keys.
 *
 * <p>A tag marks the words of one value. Each place that shows the value gives its words the tag. Labels, headings and
 * fixed text are {@link #undefined}. Only the cells of a table header get a class, the class of their column.
 */
public enum EntityTag {

    /** A word that is not a value: a label, a heading or fixed text. */
    undefined,

    // Document
    TITLE, // document title, for example "Tax Invoice"
    IN, // document number: invoice number, receipt number
    IDATE, // document date: invoice date, receipt date
    DDATE, // due date
    ODATE, // order date
    SHDATE, // shipping date
    ONUM, // order number
    CNUM, // client number
    PMODE, // payment mode, for example "Credit Card"
    PTERM, // payment terms, for example "Net 30 days"
    CUR, // currency code

    // Issuer: seller, company or employer
    SN, // name
    SA, // address
    SVAT, // VAT or TRN number
    SCID, // company id (SIREN)
    SSIRET, // SIRET
    STOA, // TOA/APE (NAF) code
    SRCS, // RCS number
    SWEB, // website
    SEMAIL, // email address
    SCN, // phone number
    SFAX, // fax number

    // Bill-to and ship-to
    BN, // billing name
    BA, // billing address
    BCN, // billing phone
    BFAX, // billing fax
    BVAT, // billing VAT or TRN number
    SHN, // shipping name
    SHA, // shipping address
    SHCN, // shipping phone
    SHFAX, // shipping fax

    // Payment (bank details)
    PBN, // bank name
    PAName, // account name
    PANum, // account number
    PBName, // branch name
    PBNum, // IBAN
    PRNum, // routing number
    PSNum, // SWIFT (BIC) code

    // Totals
    TWTX, // total without tax (subtotal)
    TD, // total discount amount
    TDR, // total discount rate
    TTX, // total tax amount
    TXR, // total tax rate
    TA, // amount to pay
    TRND, // rounding adjustment of a receipt: the amount before the rounding minus the amount to pay

    // Other invoice field
    SNO, // product EAN in the Cdiscount eco-participation table

    // Payslip
    EN, // employee name
    EA, // employee address
    EC, // employee code
    ERN, // registration number
    SSN, // social security number
    EEM, // employment (job)
    QE, // qualification, as the page shows it
    CLE, // classification
    COE, // coefficient
    DS, // start date
    SD, // seniority date
    BS, // monthly base salary
    RS, // reference salary: the lowest monthly salary of the coefficient
    HR, // hourly rate of the base salary
    MH, // monthly hours of the base salary
    PP, // pay period
    PPS, // first day of the pay period
    PPE, // last day of the pay period
    PD, // payment date
    NSI, // net taxable salary
    NSB, // net salary before income tax
    NS, // net salary to pay
    LD, // paid-leave days acquired in the year N-1
    CCN, // collective agreement

    // Product table: the header and the item cells of each column
    SNHeader, SNItem, // serial number
    QtyHeader, QtyItem, // quantity
    ItemCodeHeader, ItemCodeItem, // item code
    ItemHeader, ItemItem, // description
    ItemRateHeader, ItemRateItem, // unit price
    DiscHeader, DiscItem, // discount amount
    DiscRateHeader, DiscRateItem, // discount rate
    TaxHeader, TaxItem, // tax amount
    TaxRateHeader, TaxRateItem, // tax rate
    SubTotalHeader, SubTotalItem, // line total without tax
    TotalHeader, TotalItem, // line total with tax

    // Payslip salary table: the header and the item cells of each column
    ElementHeader, ElementItem, // element code
    RubriqueHeader, RubriqueItem, // heading of the line
    BaseHeader, BaseItem, // base
    TxSalarialHeader, TxSalarialItem, // employee rate
    CtSalarialHeader, CtSalarialItem, // employee amount
    TxPatrnlHeader, TxPatrnlItem, // employer rate
    CotPatrnlHeader, CotPatrnlItem; // employer amount

    /** The class of the header cells of a table column, for example SNHeader for the column SN (ANN-4). */
    public static EntityTag header(String column) {
        return valueOf(column + "Header");
    }

    /** The class of the item cells of a table column, for example SNItem for the column SN (ANN-4). */
    public static EntityTag item(String column) {
        return valueOf(column + "Item");
    }
}
