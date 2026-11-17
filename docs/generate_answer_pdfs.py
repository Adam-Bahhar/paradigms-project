"""Build the six academic answers from Markdown and preserve their vector diagrams."""
from pathlib import Path
import re
from html import escape
import pymupdf
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, Preformatted
from reportlab.lib import colors
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.lib.pagesizes import A4

ROOT = Path(__file__).resolve().parents[1]
for name, filename in [('Body','calibri.ttf'),('BodyBold','calibrib.ttf'),('BodyItalic','calibrii.ttf'),('Code','consola.ttf')]:
    pdfmetrics.registerFont(TTFont(name,str(Path('C:/Windows/Fonts')/filename)))
pdfmetrics.registerFontFamily('Body',normal='Body',bold='BodyBold',italic='BodyItalic',boldItalic='BodyBold')
styles=getSampleStyleSheet()
styles.add(ParagraphStyle(name='AnswerBody',fontName='Body',fontSize=11,leading=15,spaceAfter=9,allowWidows=0,allowOrphans=0))
styles.add(ParagraphStyle(name='AnswerTitle',fontName='BodyBold',fontSize=23,leading=28,spaceAfter=15,textColor=colors.HexColor('#172b45')))
styles.add(ParagraphStyle(name='AnswerHeading',fontName='BodyBold',fontSize=15,leading=19,spaceBefore=13,spaceAfter=8,keepWithNext=True,textColor=colors.HexColor('#172b45')))
styles.add(ParagraphStyle(name='AnswerSubheading',parent=styles['AnswerHeading'],fontSize=12,leading=16,spaceBefore=9))
styles.add(ParagraphStyle(name='AnswerCell',fontName='Body',fontSize=9.5,leading=13))
styles.add(ParagraphStyle(name='AnswerCode',fontName='Code',fontSize=9,leading=12,spaceBefore=5,spaceAfter=12,backColor=colors.HexColor('#f2f5f8'),borderPadding=10))

def inline(text):
    text=escape(text)
    text=re.sub(r'\[([^\]]+)\]\(([^)]+)\)',lambda m:f'<link href="{m[2]}" color="#214d7b">{m[1]}</link>' if m[2].startswith('https:') else m[1],text)
    text=re.sub(r'\*\*(.+?)\*\*',r'<b>\1</b>',text)
    return re.sub(r'`([^`]+)`',r'<font name="BodyBold">\1</font>',text)

def footer(c,doc):
    c.setStrokeColor(colors.HexColor('#d6dee8'));c.line(48,43,A4[0]-48,43)
    c.setFont('Body',9);c.setFillColor(colors.HexColor('#53647a'))
    c.drawString(48,29,'SDT / Project 5 · Recruitment and Job Application Platform')
    c.drawRightString(A4[0]-48,29,f'Page {doc.page}')

DIAGRAMS={3:[('class_diagram','Integrated UML class diagram')],4:[('sequence_apply','Candidate submits an application'),('sequence_interview','Recruiter progression and interview scheduling')],6:[('01_monolith_component','Monolith: component diagram'),('02_monolith_deployment','Monolith: deployment diagram'),('03_microservices_component','Microservices: component diagram'),('04_microservices_deployment','Microservices: deployment diagram'),('05_event_driven_component','Event-driven: component diagram'),('06_event_driven_deployment','Event-driven: deployment diagram')]}
for number in range(1,7):
    folder=ROOT/f'part1-6/q{number}';source=folder/f'question_{number}.md'
    lines=source.read_text(encoding='utf-8').splitlines();story=[];i=0
    while i<len(lines):
        line=lines[i].strip();i+=1
        if not line:continue
        if line.startswith('```'):
            code=[]
            while i<len(lines) and not lines[i].startswith('```'):code.append(lines[i]);i+=1
            i+=1;story.append(Preformatted('\n'.join(code),styles['AnswerCode']));continue
        if line.startswith('|'):
            rows=[]
            while True:
                parts=[p.strip() for p in line.strip('|').split('|')]
                if not all(re.fullmatch(r':?-+:?',p.replace(' ','')) for p in parts):rows.append([Paragraph(inline(p),styles['AnswerCell']) for p in parts])
                if i>=len(lines) or not lines[i].strip().startswith('|'):break
                line=lines[i].strip();i+=1
            count=len(rows[0]);width=A4[0]-96
            widths=[100,75,width-175] if count==3 else [width*.22]+[width*.78/(count-1)]*(count-1)
            table=Table(rows,colWidths=widths,repeatRows=1,hAlign='LEFT')
            table.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#e8eef6')),('VALIGN',(0,0),(-1,-1),'TOP'),('GRID',(0,0),(-1,-1),.4,colors.HexColor('#d6dee8')),('LEFTPADDING',(0,0),(-1,-1),8),('RIGHTPADDING',(0,0),(-1,-1),8),('TOPPADDING',(0,0),(-1,-1),8),('BOTTOMPADDING',(0,0),(-1,-1),8)]))
            story.extend([table,Spacer(1,12)]);continue
        heading=re.match(r'^(#{1,3}) (.*)',line)
        if heading:
            style={1:'AnswerTitle',2:'AnswerHeading',3:'AnswerSubheading'}[len(heading[1])]
            story.append(Paragraph(inline(heading[2]),styles[style]));continue
        bullet=None
        if line.startswith('- '):bullet='•';line=line[2:]
        elif match:=re.match(r'^(\d+\.) (.*)',line):bullet=match[1];line=match[2]
        while i<len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|- |\d+\. )',lines[i]):
            line+=' '+lines[i].strip();i+=1
        story.append(Paragraph(inline(line),styles['AnswerBody'],bulletText=bullet))
    temporary=folder/'_answer_text.pdf'
    SimpleDocTemplate(str(temporary),pagesize=A4,leftMargin=48,rightMargin=48,topMargin=45,bottomMargin=62,title=f'Question {number} — Recruitment Platform',author='SDT Project 5').build(story,onFirstPage=footer,onLaterPages=footer)
    answer=pymupdf.open(temporary);toc=[[1,f'Question {number}',1]];text_pages=len(answer)
    for stem,label in DIAGRAMS.get(number,[]):
        toc.append([1,label,len(answer)+1])
        with pymupdf.open(folder/(stem+'.pdf')) as diagram:answer.insert_pdf(diagram)
    answer.set_toc(toc);answer.set_metadata({'title':f'Question {number} — Recruitment Platform','author':'SDT Project 5'})
    (folder/f'question_{number}.pdf').write_bytes(answer.tobytes(garbage=4,deflate=True));answer.close();temporary.unlink()
    print(f'Q{number}: {text_pages} text pages, {len(DIAGRAMS.get(number,[]))} preserved diagram pages')
