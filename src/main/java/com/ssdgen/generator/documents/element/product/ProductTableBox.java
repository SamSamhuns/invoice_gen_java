package com.ssdgen.generator.documents.element.product;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import com.ssdgen.generator.documents.data.model.Address;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.Product;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.ProductContainer;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.line.VerticalLineBox;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.HashMap;
import java.util.Collection;

public class ProductTableBox extends ElementBox {

    private class ColItem {

        private float widthWeight; // higher value means col will be wider based on total avai width
        private String labelHeader;
        private String labelFooter;
        private String ValueFooter;
        private final EntityTag footerTag;

        public float getWidthWeight() {
            return widthWeight;
        }

        public String getLabelHeader() {
            return labelHeader;
        }

        public String getLabelFooter() {
            return labelFooter;
        }

        public String getValueFooter() {
            return ValueFooter;
        }

        /** The tag of the footer value: the tag of the total of the column (ANN-4). */
        public EntityTag getFooterTag() {
            return footerTag;
        }

        public ColItem(float widthWeight, String labelHeader, String labelFooter, String ValueFooter,
                EntityTag footerTag) {
            this.widthWeight = widthWeight;
            this.labelHeader = labelHeader;
            this.labelFooter = labelFooter;
            this.ValueFooter = ValueFooter;
            this.footerTag = footerTag;
        }

        @Override
        public String toString() {
            return "ColItem{" +
                    ", widthWeight=" + widthWeight +
                    ", labelHeader=" + labelHeader +
                    ", labelFooter=" + labelFooter +
                    ", ValueFooter=" + ValueFooter +
                    '}';
        }

        /*
         * ColumnProduct{
         * widthWeight=1.5
         * labelHeader=VAT Amt
         * labelFooter=VAT Total Amt
         * ValueFooter=100
         * }
         */
    }

    private final int candSize;
    private final PDFont fontN;
    private final PDFont fontB;
    private final PDFont fontI;
    private final float fontSizeSmall;
    private final float fontSizeBig;
    private final float width;
    private final Color lineStrokeColor;
    private final float tableTopPosX;
    private final float tableTopPosY;
    private final float tableWidth;

    private final InvoiceModel model;
    private final InvoiceAnnotModel annot;
    private final Map<String, Boolean> proba;

    private VerticalContainer vContainer;
    private final List<HorizontalLineBox> hLines = new ArrayList<HorizontalLineBox>();
    private final List<VerticalLineBox> vLines = new ArrayList<VerticalLineBox>();

    private String tableTopInfo;
    private List<String> tableHeaders;
    private float[] configRow;
    private Map<String, ColItem> itemMap;

    private final Random rnd;
    private static final Collection<String> numericalHdrs = Arrays.asList("ItemRate", "Disc", "Tax", "SubTotal",
            "Total");
    /**
     * The padding in points on the left and on the right of the text of a cell. The column lines of this table and of
     * the Nature&Decouvertes layout are 1 pt wide, at the left edge of the table and 2 pt left of each other column. A
     * cell text with this padding ends 0.5 pt or more before a line, also when it fills its column (VAL-13, VAL-17).
     * The texts of two cells on one line are 6 pt or more apart.
     */
    private static final float CELL_PADDING = 3;
    /**
     * The column of this table that has the field of each column of the receipt and SSD product tables. The cells of
     * those tables get the classes of this column (ANN-4).
     */
    static final Map<String, String> PRODUCT_COLUMNS = Map.of("PD", "Item", "QTY", "Qty", "UP", "ItemRate", "TXR",
            "TaxRate", "PTWTX", "SubTotal", "SNO", "SN");
    // This list also order determins which fields to display in table
    // candTableSize allows to further filter the ppssible values, lower
    // candTableSize means table with fewer cols
    private static final List<List<String>> candidateTableHeaders = Arrays.asList(
            Arrays.asList("SN", "Tax", "Total"),
            Arrays.asList("Item", "Tax", "Total"),
            Arrays.asList("Item", "TaxRate", "Total"),
            Arrays.asList("SN", "Item", "Tax", "Total"),
            Arrays.asList("Item", "ItemCode", "Tax", "Total"),
            Arrays.asList("SN", "Item", "Disc", "Total"),
            Arrays.asList("Item", "Qty", "ItemRate", "Tax", "Total"),
            Arrays.asList("SN", "Item", "Tax", "TaxRate", "Total"),
            Arrays.asList("Item", "Qty", "ItemRate", "SubTotal", "Total"),
            Arrays.asList("Item", "Qty", "Tax", "SubTotal", "Total"),
            Arrays.asList("SN", "Item", "Qty", "ItemRate", "Tax", "Total"),
            Arrays.asList("SN", "Item", "Qty", "ItemRate", "SubTotal", "Total"),
            Arrays.asList("SN", "Qty", "Item", "ItemRate", "Disc", "Tax", "Total"),
            Arrays.asList("SN", "Item", "Disc", "DiscRate", "Tax", "TaxRate", "Total"),
            Arrays.asList("SN", "Qty", "ItemRate", "Tax", "TaxRate", "SubTotal", "Total"),
            Arrays.asList("Item", "Qty", "ItemRate", "Tax", "TaxRate", "SubTotal", "Total"),
            Arrays.asList("SN", "Qty", "Item", "ItemRate", "Disc", "TaxRate", "Tax", "Total"),
            Arrays.asList("ItemCode", "Qty", "Item", "ItemRate", "Disc", "TaxRate", "Tax", "Total"),
            Arrays.asList("SN", "Item", "Qty", "ItemRate", "Disc", "Tax", "TaxRate", "Total"),
            Arrays.asList("SN", "Item", "ItemCode", "Qty", "ItemRate", "Tax", "TaxRate", "Total"),
            Arrays.asList("SN", "ItemCode", "Item", "Qty", "ItemRate", "Tax", "TaxRate", "Total"),
            Arrays.asList("SN", "ItemCode", "Item", "Disc", "DiscRate", "Tax", "TaxRate", "Total"),
            Arrays.asList("SN", "Item", "Qty", "ItemRate", "Tax", "TaxRate", "SubTotal", "Total"));
    // item table list top info
    private static final Map<String, List<String>> candidateTableTopInfo = new HashMap<>();
    static {
        candidateTableTopInfo.put("fr", Arrays.asList(
                "(Transaction|Nature de la Transaction|Type de Transaction) : (Achat|Vente)",
                "(Votre commande|Commande)",
                ""));
        candidateTableTopInfo.put("en", Arrays.asList(
                "(Transaction|Nature of Transaction|Transaction Type): (Purchase|Sale)",
                "(Purchase|Sale) Order information",
                "(Your Order|Order|Order Details|Order Summary)",
                "Please pay upon receipt",
                "All prices are in",
                "Original",
                ""));
    }

    public float[] getConfigRow() {
        return configRow;
    }

    @Override
    public String toString() {
        return "ProductTableBox{" +
                "tableTopInfo=" + tableTopInfo +
                "tableHeaders=" + tableHeaders +
                "configRow=" + configRow +
                '}';
    }

    public ProductTableBox(PDFont fontN, PDFont fontB, PDFont fontI,
            float fontSizeSmall, float fontSizeBig,
            float width, Color lineStrokeColor,
            float tableTopPosX, float tableTopPosY, float tableWidth,
            InvoiceModel model, InvoiceAnnotModel annot, Map<String, Boolean> proba) throws Exception {
        // All tableHeaders are considered
        this(candidateTableHeaders.size(), fontN, fontB, fontI, fontSizeSmall, fontSizeBig,
                width, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
    }

    public ProductTableBox(int candTableSize,
            PDFont fontN, PDFont fontB, PDFont fontI,
            float fontSizeSmall, float fontSizeBig,
            float width, Color lineStrokeColor,
            float tableTopPosX, float tableTopPosY, float tableWidth,
            InvoiceModel model, InvoiceAnnotModel annot, Map<String, Boolean> proba) throws Exception {
        // candTableSize refers to the number of tableHeaders to consider, larger size
        // would mean more proba of longer headers
        this.candSize = Math.min(candTableSize, candidateTableHeaders.size());

        this.fontN = fontN;
        this.fontB = fontB;
        this.fontI = fontI;
        this.fontSizeSmall = fontSizeSmall;
        this.fontSizeBig = fontSizeBig;
        this.width = width;
        this.lineStrokeColor = lineStrokeColor;
        this.tableTopPosX = tableTopPosX;
        this.tableTopPosY = tableTopPosY;
        this.tableWidth = tableWidth;

        this.model = model;
        this.annot = annot;
        this.proba = proba;
        this.rnd = model.getRandom();

        this.init();
    }

    private void init() throws Exception {
        boolean upperCap = rnd.nextBoolean(); // table header items case
        Color black = Color.BLACK;
        Color white = Color.WHITE;
        Color lgray = new Color(239, 239, 239);
        PDFont fontNB = rnd.nextBoolean() ? fontN : fontB;
        Company company = model.getCompany();
        ProductContainer pc = model.getProductContainer();

        // check if cur should be included in table amt items. The currency after an amount is a word of its own (CUR).
        String amtSuffix = "";
        String cur = pc.getCurrency();
        if (proba.get("currency_in_table_items")) {
            amtSuffix = " " + cur;
            annot.getTotal().setCurrency(cur);
        }

        float tableRightPosX = tableTopPosX + tableWidth;
        // table main vContainer
        vContainer = new VerticalContainer(tableTopPosX, tableTopPosY, width);

        // Building Header Item labels, table values and footer labels list
        Map<String, ColItem> itemMap = new HashMap<>();
        // Hdr Identifier Width-weight Column Label Head Col Label Footer Col Value
        // Footer, Footer value tag
        itemMap.put("SN", new ColItem(1.00f, pc.getsnHead(), "", "", EntityTag.undefined));
        itemMap.put("Qty", new ColItem(1.00f, pc.getQtyHead(), "", "", EntityTag.undefined));
        itemMap.put("ItemCode", new ColItem(1.09f, pc.getCodeHead(), "", "", EntityTag.undefined));
        itemMap.put("Item", new ColItem(3.50f, pc.getNameHead(), "", "", EntityTag.undefined));
        itemMap.put("ItemRate",
                new ColItem(1.55f, pc.getUPHead(), pc.getTotalHead(), pc.getFmtTotal(), EntityTag.TWTX));
        itemMap.put("Disc", new ColItem(1.55f, pc.getDiscountHead(), pc.getDiscountTotalHead(),
                pc.getFmtTotalDiscount(), EntityTag.TD));
        itemMap.put("DiscRate", new ColItem(1.50f, pc.getDiscountRateHead(), pc.getDiscountRateTotalHead(),
                pc.getFmtTotalDiscountRate(), EntityTag.TDR));
        itemMap.put("Tax",
                new ColItem(1.55f, pc.getTaxHead(), pc.getTaxTotalHead(), pc.getFmtTotalTax(), EntityTag.TTX));
        itemMap.put("TaxRate", new ColItem(1.50f, pc.getTaxRateHead(), pc.getTaxRateTotalHead(),
                pc.getFmtTotalTaxRate(), EntityTag.TXR));
        itemMap.put("SubTotal", new ColItem(1.55f, pc.getTotalHead(), pc.getTotalHead(), pc.getFmtTotalWithDiscount(),
                EntityTag.TWTX));
        itemMap.put("Total", new ColItem(1.55f, pc.getWithTaxTotalHead(), pc.getWithTaxAndDiscountTotalHead(),
                pc.getFmtTotalWithTaxAndDiscount(), EntityTag.TA));

        // randomly selected tableHeaders and the header text of each column
        List<String> tableHeaders = candidateTableHeaders.get(rnd.nextInt(candSize));
        List<String> hdrLabels = new ArrayList<>();
        float[] weights = new float[tableHeaders.size()];
        float[] minWidths = new float[tableHeaders.size()];
        for (int i = 0; i < tableHeaders.size(); i++) {
            String tableHeader = tableHeaders.get(i);
            String hdrLabel = itemMap.get(tableHeader).getLabelHeader();
            String tableHdrLabel = upperCap ? hdrLabel.toUpperCase(Locale.ROOT) : hdrLabel;
            // if numerical header used, check if cur needs to appended at the end
            if (proba.get("currency_in_table_headers") && !proba.get("currency_in_table_items")
                    && numericalHdrs.contains(tableHeader)) {
                tableHdrLabel += " (" + cur + ")";
            }
            hdrLabels.add(tableHdrLabel);
            weights[i] = itemMap.get(tableHeader).getWidthWeight();
            // A header word does not break between two characters (VAL-11). The width includes the padding.
            minWidths[i] = headerCell(fontNB, tableHdrLabel, Color.BLACK, null, HAlign.LEFT, EntityTag.undefined)
                    .getWidestWordWidth();
        }

        HAlign tableHdrAlign = proba.get("table_center_align_items") ? HAlign.CENTER : HAlign.LEFT;
        // table header text colors
        Color hdrTextColor = proba.get("table_hdr_black_text") ? black : white; // hdrTextColor black (predominantly) or
                                                                                // white
        Color hdrBgColor = (hdrTextColor == white) ? black
                : Arrays.asList(Color.GRAY, lgray, white).get(rnd.nextInt(3)); // hdrBgColor should be contrasting to
                                                                               // hdrTextColor

        // table top info, randomly select tableTopInfo based on lang
        List<String> tableTopTexts = candidateTableTopInfo.get(model.getLang());
        String tableTopText = HelperRegex.generate(tableTopTexts.get(rnd.nextInt(tableTopTexts.size())), rnd);
        tableTopText = (hdrBgColor == white) ? "" : tableTopText;
        String tableTopCur = tableTopText.equals("All prices are in") ? " " + cur : "";
        if (!tableTopCur.isEmpty()) {
            annot.getTotal().setCurrency(cur);
        }

        vContainer.addElement(new SimpleTextBox(((rnd.nextInt(100) < 40) ? fontN : fontB), 9, 0, 0,
                List.of(new Part(tableTopText), new Part(tableTopCur, EntityTag.CUR))));
        vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 1));

        float tableTopTextHeight = vContainer.getBBox().getHeight();

        // table top horizontal line
        hLines.add(new HorizontalLineBox(tableTopPosX, tableTopPosY - tableTopTextHeight, tableRightPosX,
                tableTopPosY - tableTopTextHeight, lineStrokeColor));

        // The cells of the item rows, and the annotation of each item
        String quantity;
        String snNum;
        String qtySuffix = rnd.nextBoolean() ? " " + pc.getQtySuffix() : "";
        Color cellTextColor;
        Color cellBgColor;
        List<SimpleTextBox[]> itemCells = new ArrayList<>();
        List<Color> itemColors = new ArrayList<>();
        for (int w = 0; w < pc.getProducts().size(); w++) {
            Product randomProduct = pc.getProducts().get(w);
            cellTextColor = black;
            cellBgColor = randomProduct.getName().equalsIgnoreCase("shipping") ? lgray : white;
            quantity = randomProduct.getName().equalsIgnoreCase("shipping") ? ""
                    : randomProduct.getQuantity() + qtySuffix;
            snNum = randomProduct.getName().equalsIgnoreCase("shipping") ? "" : Integer.toString(w + 1);

            InvoiceAnnotModel.Item randomItem = new InvoiceAnnotModel.Item();
            SimpleTextBox[] cells = new SimpleTextBox[tableHeaders.size()];
            for (int i = 0; i < tableHeaders.size(); i++) {
                String tableHeader = tableHeaders.get(i);
                String cellText = "";
                PDFont cellFont = fontN;
                HAlign cellAlign = tableHdrAlign;
                switch (tableHeader) {
                    case "SN":
                        cellText = snNum;
                        randomItem.setSerialNumber(cellText);
                        break;
                    case "Qty":
                        cellText = quantity;
                        randomItem.setQuantity(cellText);
                        break;
                    case "ItemCode":
                        cellText = randomProduct.getCode();
                        randomItem.setItemCode(cellText);
                        break;
                    case "Item":
                        cellFont = fontNB;
                        cellText = randomProduct.getName();
                        randomItem.setDescription(VerifCharEncoding.shownText(cellText, cellFont));
                        break;
                    case "ItemRate":
                        cellText = randomProduct.getFmtPrice();
                        randomItem.setUnitPrice(cellText);
                        break;
                    case "Disc":
                        cellText = randomProduct.getFmtTotalDiscount();
                        randomItem.setDiscount(cellText);
                        break;
                    case "DiscRate":
                        cellText = randomProduct.getFmtDiscountRate();
                        randomItem.setDiscountRate(cellText);
                        break;
                    case "Tax":
                        cellText = randomProduct.getFmtTotalTax();
                        randomItem.setTax(cellText);
                        break;
                    case "TaxRate":
                        cellText = randomProduct.getFmtTaxRate();
                        randomItem.setTaxRate(cellText);
                        break;
                    case "SubTotal":
                        cellText = randomProduct.getFmtTotalPriceWithDiscount();
                        randomItem.setSubTotal(cellText);
                        break;
                    case "Total":
                        cellText = randomProduct.getFmtTotalPriceWithTaxAndDiscount();
                        randomItem.setTotal(cellText);
                        break;
                }
                cellBgColor = proba.get("alternate_table_items_bg_color") && w % 2 == 0 ? lgray : cellBgColor;
                cells[i] = padded(new SimpleTextBox(cellFont, fontSizeSmall, 0, 0, Part.withCurrency(cellText,
                        EntityTag.item(tableHeader), numericalHdrs.contains(tableHeader) ? amtSuffix : ""),
                        cellTextColor, cellBgColor, cellAlign));
            }
            annot.getItems().add(randomItem);
            itemCells.add(cells);
            itemColors.add(cellBgColor);
        }

        // The cells of the footer with one row of labels and one row of values
        boolean singleRowFooter = !proba.get("table_footer_multi_row") && proba.get("table_footer_single_row");
        List<SimpleTextBox[]> footerCells = new ArrayList<>();
        if (singleRowFooter) {
            SimpleTextBox[] labels = new SimpleTextBox[tableHeaders.size()];
            SimpleTextBox[] values = new SimpleTextBox[tableHeaders.size()];
            for (int i = 0; i < tableHeaders.size(); i++) {
                ColItem column = itemMap.get(tableHeaders.get(i));
                labels[i] = padded(new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                        (upperCap ? column.getLabelFooter().toUpperCase(Locale.ROOT) : column.getLabelFooter()),
                        tableHdrAlign));
                values[i] = padded(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, Part.withCurrency(
                        column.getValueFooter(), column.getFooterTag(),
                        numericalHdrs.contains(tableHeaders.get(i)) ? amtSuffix : ""), Color.BLACK, null,
                        tableHdrAlign));
            }
            footerCells.add(labels);
            footerCells.add(values);
        }

        // Each column is at least as wide as the widest word of each of its cells. Thus no word breaks between two
        // characters (VAL-11, VAL-17).
        for (List<SimpleTextBox[]> rows : List.of(itemCells, footerCells)) {
            for (SimpleTextBox[] row : rows) {
                for (int i = 0; i < row.length; i++) {
                    minWidths[i] = Math.max(minWidths[i], row[i].getWidestWordWidth());
                }
            }
        }
        float[] configRow = TableRowBox.columnWidths(weights, minWidths, tableWidth);

        // table item list head
        TableRowBox row1 = new TableRowBox(configRow, 0, 0);
        for (int i = 0; i < tableHeaders.size(); i++) {
            // All the words of a header cell get the class of the column, not of the label (ANN-4)
            row1.addElement(headerCell(fontNB, hdrLabels.get(i), hdrTextColor, hdrBgColor, tableHdrAlign,
                    EntityTag.header(tableHeaders.get(i))), false);
        }
        row1.setBackgroundColor(hdrBgColor);

        vContainer.addElement(row1);
        vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
        vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));

        // table item list body
        for (int w = 0; w < itemCells.size(); w++) {
            TableRowBox productLine = new TableRowBox(configRow, 0, 0);
            for (SimpleTextBox cell : itemCells.get(w)) {
                productLine.addElement(cell, false);
            }
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            productLine.setBackgroundColor(itemColors.get(w));
            vContainer.addElement(productLine);
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
        }

        vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
        vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
        float tableItemsHeight = vContainer.getBBox().getHeight() - tableTopTextHeight;
        vContainer.addElement(new SimpleTextBox(fontN, 9, 0, 0, ""));
        vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));

        if (proba.get("table_footer_multi_row")) {
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            float unitWidth = (width - 60) / 6f; // row to be divided into 6 units
            float[] configFooterRow = { 5f * unitWidth, unitWidth }; // must add to vContainer width-60
            for (int i = 0; i < tableHeaders.size(); i++) {
                TableRowBox footerInvoice = new TableRowBox(configFooterRow, 0, 25);
                String tableHeader = tableHeaders.get(i);
                String hdrLabel = itemMap.get(tableHeader).getLabelFooter();
                String hdrValue = itemMap.get(tableHeader).getValueFooter();
                footerInvoice.addElement(new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                        (upperCap ? hdrLabel.toUpperCase(Locale.ROOT) : hdrLabel), HAlign.RIGHT), false);
                // The value and its currency keep their case, as in the JSON (ANN-8)
                footerInvoice.addElement(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, Part.withCurrency(hdrValue,
                        itemMap.get(tableHeader).getFooterTag(), numericalHdrs.contains(tableHeader) ? amtSuffix : ""),
                        Color.BLACK, null, HAlign.RIGHT), false);
                vContainer.addElement(footerInvoice);

                switch (tableHeader) {
                    case "Tax":
                        annot.getTotal().setTaxPrice(hdrValue);
                        break;
                    case "TaxRate":
                        annot.getTotal().setTaxRate(hdrValue);
                        break;
                    case "Disc":
                        annot.getTotal().setDiscountPrice(hdrValue);
                        break;
                    case "DiscRate":
                        annot.getTotal().setDiscountRate(hdrValue);
                        break;
                    case "ItemRate":
                        annot.getTotal().setSubtotalPrice(hdrValue);
                        break;
                    case "SubTotal":
                        annot.getTotal().setSubtotalPrice(hdrValue);
                        break;
                    case "Total":
                        annot.getTotal().setTotalPrice(hdrValue);
                        break;
                }
            }
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
        } else if (singleRowFooter) {
            // Footer Labels for final total amount, tax and discount
            TableRowBox titleTotalInvoice = new TableRowBox(configRow, 0, 0);
            for (SimpleTextBox label : footerCells.get(0)) {
                titleTotalInvoice.addElement(label, false);
            }
            vContainer.addElement(titleTotalInvoice);

            vContainer.addElement(new SimpleTextBox(fontN, 9, 0, 0, ""));
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));

            // Footer Numerical formatted values for final total amount, tax and discount
            TableRowBox totalInvoice1 = new TableRowBox(configRow, 0, 0);
            for (int i = 0; i < tableHeaders.size(); i++) {
                String tableHeader = tableHeaders.get(i);
                String hdrValue = itemMap.get(tableHeader).getValueFooter();
                totalInvoice1.addElement(footerCells.get(1)[i], false);
                switch (tableHeader) {
                    case "Tax":
                        annot.getTotal().setTaxPrice(hdrValue);
                        break;
                    case "TaxRate":
                        annot.getTotal().setTaxRate(hdrValue);
                        break;
                    case "Disc":
                        annot.getTotal().setDiscountPrice(hdrValue);
                        break;
                    case "DiscRate":
                        annot.getTotal().setDiscountRate(hdrValue);
                        break;
                    case "ItemRate":
                        annot.getTotal().setSubtotalPrice(hdrValue);
                        break;
                    case "SubTotal":
                        annot.getTotal().setSubtotalPrice(hdrValue);
                        break;
                    case "Total":
                        annot.getTotal().setTotalPrice(hdrValue);
                        break;
                }
            }
            vContainer.addElement(totalInvoice1);

            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
        }

        // Add registered address information
        if (proba.get("registered_address_info")) {
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));

            Address address = company.getAddress();
            String vendorAddr = String.format("%s, %s, %s, %s, %s", address.getLine1(), address.getLine2(),
                    address.getZip(), address.getCity(), address.getCountry());
            SimpleTextBox addressFooter = new SimpleTextBox(fontN, fontSizeBig, 0, 0,
                    List.of(new Part("Registered Address for "), new Part(company.getName(), EntityTag.SN),
                            new Part(", "), new Part(vendorAddr, EntityTag.SA)));
            addressFooter.setWidth(500);
            vContainer.addElement(addressFooter);
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));

            annot.getVendor().setVendorName(VerifCharEncoding.shownText(company.getName(), fontN));
            // The address with the separators of the page (ANN-8)
            annot.getVendor().setVendorAddr(VerifCharEncoding.shownText(vendorAddr, fontN));
            annot.getVendor().setVendorPOBox(VerifCharEncoding.shownText(address.getZip(), fontN));
        } else if (proba.get("total_in_words")) {
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));

            // the words spell the total that the table and the JSON show (VAL-2), in the language of the locale tag,
            // for example en-GB
            String totalInWordsText = HelperCommon.spellout_number(
                    pc.getTotalWithTaxAndDiscount(),
                    Locale.forLanguageTag(model.getLocale()));
            totalInWordsText = "Total in Words: " + totalInWordsText;
            totalInWordsText = (rnd.nextInt(100) < 50) ? totalInWordsText.toUpperCase(Locale.ROOT) : totalInWordsText;

            // The currency keeps its case, as in the JSON (ANN-8)
            SimpleTextBox totalInWordsFooter = new SimpleTextBox(fontN, fontSizeBig + 1, 0, 0,
                    List.of(new Part(totalInWordsText), new Part(" " + cur, EntityTag.CUR)));
            totalInWordsFooter.setWidth(500);
            vContainer.addElement(totalInWordsFooter);
            vContainer.addElement(new BorderBox(white, white, 0, 0, 0, 0, 5));
            vContainer.addElement(new HorizontalLineBox(0, 0, tableWidth, 0, lineStrokeColor));
            annot.getTotal().setCurrency(cur);
        }

        // Add vertical borders to table cell items if table cell is CENTER aligned
        // horizontally
        if (tableHdrAlign == HAlign.CENTER && proba.get("draw_table_vertical_lines")) {
            float xPos = tableTopPosX;
            float yPos = tableTopPosY - tableTopTextHeight;
            vLines.add(new VerticalLineBox(xPos, yPos, xPos, yPos - tableItemsHeight, lineStrokeColor));
            xPos += configRow[0];
            for (int i = 1; i < configRow.length; i++) {
                vLines.add(new VerticalLineBox(xPos - 2, yPos, xPos - 2, yPos - tableItemsHeight, lineStrokeColor));
                xPos += configRow[i];
            }
            vLines.add(new VerticalLineBox(tableRightPosX, yPos, tableRightPosX, yPos - tableItemsHeight,
                    lineStrokeColor));
        }

        this.tableTopInfo = tableTopText;
        this.tableHeaders = tableHeaders;
        this.configRow = configRow;
        this.itemMap = itemMap;
    }

    /**
     * A cell of the header row. The line below the row is 1 pt wide, and its middle is at the bottom of the row. The
     * bottom padding of 1 pt keeps the text, with its descenders, 0.5 pt or more above the line.
     */
    private SimpleTextBox headerCell(PDFont font, String label, Color textColor, Color backgroundColor, HAlign align,
            EntityTag tag) throws Exception {
        SimpleTextBox cell = new SimpleTextBox(font, fontSizeBig, 0, 0, label, textColor, backgroundColor, align, tag);
        cell.setPadding(CELL_PADDING, 0, CELL_PADDING, 1);
        return cell;
    }

    // Gives a cell the padding that keeps its text apart from the column lines and from the next cell
    private static SimpleTextBox padded(SimpleTextBox cell) {
        cell.setPadding(CELL_PADDING, 0, CELL_PADDING, 0);
        return cell;
    }

    @Override
    public BoundingBox getBBox() {
        return vContainer.getBBox();
    }

    @Override
    public void setWidth(float width) throws Exception {
        vContainer.getBBox().setWidth(width);
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        vContainer.translate(offsetX, offsetY);
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        vContainer.build(stream, writer);
        for (VerticalLineBox line : vLines)
            line.build(stream, writer);
        for (HorizontalLineBox line : hLines)
            line.build(stream, writer);
    }
}
