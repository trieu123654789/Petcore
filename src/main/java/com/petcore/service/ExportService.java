package com.petcore.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.FontFactory;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final OrderService orderService;

    public byte[] exportOrdersToExcel() throws IOException {
        List<com.petcore.entity.Order> orders = orderService.getRecentOrders(1000);
        try (org.apache.poi.ss.usermodel.Workbook workbook = new XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Don hang");

            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 11);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.CORAL.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] headers = {"Ma don", "Khach hang", "Dia chi", "Phuong thuc TT", "Tong tien", "Trang thai", "Ngay tao"};
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            int rowNum = 1;
            for (com.petcore.entity.Order o : orders) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue("#PC-" + o.getOrderId());
                String userName = o.getUser() != null ? (o.getUser().getFullName() != null ? o.getUser().getFullName() : o.getUser().getEmail()) : "";
                row.createCell(1).setCellValue(userName);
                row.createCell(2).setCellValue(o.getShippingAddress() != null ? o.getShippingAddress() : "");
                row.createCell(3).setCellValue(o.getPaymentMethod() != null ? o.getPaymentMethod() : "COD");
                row.createCell(4).setCellValue(o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0);
                row.createCell(5).setCellValue(o.getStatus() != null ? o.getStatus() : "");
                if (o.getCreatedAt() != null) {
                    row.createCell(6).setCellValue(o.getCreatedAt().format(fmt));
                }
            }

            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            workbook.write(bos);
            return bos.toByteArray();
        }
    }

    public byte[] exportOrdersToPdf() throws IOException {
        List<com.petcore.entity.Order> orders = orderService.getRecentOrders(1000);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4);

        try {
            PdfWriter.getInstance(doc, bos);
            doc.open();

            com.lowagie.text.Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, java.awt.Color.DARK_GRAY);
            com.lowagie.text.Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, java.awt.Color.GRAY);
            com.lowagie.text.Font headerFontWhite = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, java.awt.Color.WHITE);
            com.lowagie.text.Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, java.awt.Color.BLACK);

            doc.add(new Paragraph("PetCore - Danh sach don hang", titleFont));
            doc.add(new Paragraph("Ngay xuat: " + java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), subtitleFont));
            doc.add(new Paragraph("\n"));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{10, 15, 25, 12, 15, 12});

            java.awt.Color headerBg = new java.awt.Color(184, 112, 63);
            String[] headers = {"Ma don", "Khach hang", "Dia chi", "PT TT", "Tong tien", "Trang thai"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFontWhite));
                cell.setBackgroundColor(headerBg);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            for (com.petcore.entity.Order o : orders) {
                table.addCell(new PdfPCell(new Phrase("#PC-" + o.getOrderId(), cellFont)));
                String userName = o.getUser() != null ? (o.getUser().getFullName() != null ? o.getUser().getFullName() : o.getUser().getEmail()) : "";
                table.addCell(new PdfPCell(new Phrase(userName, cellFont)));
                table.addCell(new PdfPCell(new Phrase(o.getShippingAddress() != null ? o.getShippingAddress() : "", cellFont)));
                table.addCell(new PdfPCell(new Phrase(o.getPaymentMethod() != null ? o.getPaymentMethod() : "COD", cellFont)));
                String total = o.getTotalAmount() != null ? String.format("%,.0f VND", o.getTotalAmount().doubleValue()) : "0";
                table.addCell(new PdfPCell(new Phrase(total, cellFont)));
                table.addCell(new PdfPCell(new Phrase(o.getStatus() != null ? o.getStatus() : "", cellFont)));
            }

            doc.add(table);
        } catch (Exception e) {
            throw new IOException("Error generating PDF", e);
        } finally {
            doc.close();
        }

        return bos.toByteArray();
    }
}
