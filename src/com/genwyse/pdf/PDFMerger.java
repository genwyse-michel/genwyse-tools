package com.genwyse.pdf;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

import org.apache.log4j.Logger;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfAction;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfDestination;
import com.itextpdf.text.pdf.PdfImportedPage;
import com.itextpdf.text.pdf.PdfName;
import com.itextpdf.text.pdf.PdfOutline;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfWriter;

public class PDFMerger {
  private static final Logger logger = Logger.getLogger(PDFMerger.class);

  private PdfWriter writer;
  private Document document;
  
  private int totalPages = 0;
  private int lastPage = 0;
  String pageFormat = "";
  int fontSize = 9;
  BaseFont pageFont = null;
  private boolean mergerOK = false;
  FileOutputStream outputStream = null;
  File outFile = null;
  int bookmarkShow = 0;
  
  public boolean isOpen () { return mergerOK; }
  
  public PDFMerger (File out_file, int bookmark_show)
  {
    this (out_file, "%d/%d", null, 0, bookmark_show);
  }
  
  public PDFMerger (File out_file, String page_format, String font_path, int font_size, int bookmark_show) {
    document = new Document();
    outFile = out_file;
    bookmarkShow = bookmark_show;
    String out_path = outFile.getAbsolutePath();
    try {
      outputStream = new FileOutputStream(out_path);
      writer = PdfWriter.getInstance(document, outputStream);
      
      writer.setPdfVersion(PdfWriter.PDF_VERSION_1_4);
      writer.setPDFXConformance(PdfWriter.PDFA1B);
      writer.createXmpMetadata();

      if (bookmarkShow>0) {
        writer.setViewerPreferences(PdfWriter.PageModeUseOutlines);
      }
      document.open();
      
      mergerOK = true;
    } catch (FileNotFoundException e) {
      logger.error("Impossible de créer le fichier PDF " + out_path + ": "+e.getMessage());
    } catch (DocumentException e) {
      logger.error("Erreur de la bibliothèque PDF: " + e.getMessage());
    }

    pageFormat = page_format;
    if (font_size!=0) {
      fontSize = fontSize;
    }
    if (pageFormat!=null && !"".equals(pageFormat)) {
      try {
        if (font_path==null) {
          font_path = "c:/windows/fonts/arial.ttf";
        }
        pageFont = BaseFont.createFont(font_path, BaseFont.CP1252, BaseFont.EMBEDDED);
      } catch (DocumentException e) {
        logger.error("Impossible de créer la police pour les numéros de page: "+e.getMessage());
        e.printStackTrace();
      } catch (IOException e) {
        logger.error("Impossible de créer la police pour les numéros de page: "+e.getMessage());
        e.printStackTrace();
      }
    }
  }

  public boolean checkFile (File f)
  {
    PdfReader in_reader;
    try {
      in_reader = new PdfReader(f.getAbsolutePath());
      totalPages += in_reader.getNumberOfPages();
      in_reader.close();
    } catch (IOException e) {
      logger.error("Problème de lecture du fichier "+f.getAbsolutePath()+":"+e.getMessage());
      return false;
    }
    return true;
  }
  
  public int getNextPageNumber ()
  {
    return lastPage+1;
  }
  
  public int getTotalPageCount()
  {
    return totalPages;
  }
  
  public boolean add(File f, String bookmark_text)
  {
    int in_page = 0;
    PdfReader in_reader;
    try {
      in_reader = new PdfReader(f.getAbsolutePath());
      PdfContentByte out_content = writer.getDirectContent();
      Document document = out_content.getPdfDocument();
      PdfOutline outline_root = out_content.getRootOutline();

      // Create a new page in the target for each source page.
      
      while (in_page < in_reader.getNumberOfPages()) {
        in_page++;
        PdfImportedPage page = writer.getImportedPage(in_reader, in_page);
        float page_h = page.getHeight();
        float page_w = page.getWidth();
        Rectangle page_size = new Rectangle(page_w, page_h);
        document.setPageSize(page_size);
        document.newPage();
        lastPage++;

        if (in_page==1 && bookmark_text!=null && !"".equals(bookmark_text)) {
          // Marque-page vers le début du chapitre
          PdfAction bookmark_action = PdfAction.gotoLocalPage(lastPage, new PdfDestination(PdfDestination.FIT), writer);
          PdfOutline oline = new PdfOutline(outline_root, bookmark_action, bookmark_text);
          if (bookmarkShow<2) {
            oline.setOpen(false);
          }
        }
        out_content.addTemplate(page, 0, 0);

        // Code for pagination.
        if (pageFont!=null) {
          out_content.beginText();
          out_content.setFontAndSize(pageFont, 9);
          String page_info = String.format(pageFormat, lastPage, totalPages);
          out_content.showTextAligned(PdfContentByte.ALIGN_CENTER, page_info, page_w-30, 8, 0);
          out_content.endText();
        }
      }
      in_reader.close();
    } catch (IOException e) {
      // TODO Auto-generated catch block
      logger.error("Erreur dans le traitement du fichier " + f.getAbsolutePath() + ": "+e.getMessage());
      return false;
    }
    return true;
  }

  public boolean close ()
  {
    try {
      outputStream.flush();
      document.close();
      outputStream.close();
      return true;
    } catch (IOException e) {
      // TODO Auto-generated catch block
      logger.error("Erreur dans la production du fichier " + outFile.getAbsolutePath() + ": "+e.getMessage());
      return false;
    }

  }
}
