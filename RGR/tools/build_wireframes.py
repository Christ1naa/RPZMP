from pathlib import Path
from html import escape
from PIL import Image,ImageDraw,ImageFont

out=Path(__file__).resolve().parents[1]/'docs/diagrams'
image=Image.new('RGB',(1260,1190),'white');draw=ImageDraw.Draw(image)
font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',20)
small=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',18)
svg=['<svg xmlns="http://www.w3.org/2000/svg" width="1260" height="1190" viewBox="0 0 1260 1190"><rect width="1260" height="1190" fill="white"/>']
def rect(x,y,w,h,fill='#F5F8FA',stroke='#526677'):
    draw.rectangle((x,y,x+w,y+h),fill=fill,outline=stroke,width=2)
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{fill}" stroke="{stroke}" stroke-width="2"/>')
def text(x,y,value,size=20):
    draw.text((x,y),value,font=font if size==20 else small,fill='#1C283A')
    svg.append(f'<text x="{x}" y="{y+size}" font-family="Arial" font-size="{size}" fill="#1C283A">{escape(value)}</text>')
panels=[
('Каталог',[('field','Пошук за назвою / адресою'),('field','Тип / сортування'),('button','Додати об’єкт'),('card','Назва, тип, адреса'),('card','Відкрити об’єкт')]),
('Деталі об’єкта',[('card','Назва / адреса / тип'),('field','Редагувати об’єкт'),('button','Показники'),('button','Прогноз / аналітика'),('button','Документи та звіт')]),
('Показники',[('field','Дата РРРР-ММ-ДД'),('field','Споживання, кВт·год'),('button','Зберегти / імпорт / API'),('field','Період / сортування'),('card','Історія Room')]),
('Прогноз',[('field','Горизонт, 1–365 діб'),('card','Підсумкові кВт·год'),('card','Середнє / n / дати'),('field','Недостатня історія / помилка'),('field','Припущення моделі')]),
('Аналітика',[('field','Період від / до'),('card','Сума / середнє / n'),('chart','Графік та підказка'),('field','Попередній період'),('field','Порівняння об’єктів')]),
('Документи',[('button','Додати фото / PDF / DOCX'),('card','Вкладення / керування'),('field','Період звіту'),('button','Сформувати / зберегти PDF'),('card','Перегляд фото / документа')])]
for index,(name,items) in enumerate(panels):
    x=30+(index%3)*410;y=60+(index//3)*555
    rect(x,y,380,520,'white');rect(x,y,380,55,'#E7F2F2');text(x+14,y+16,name)
    for row,(kind,label) in enumerate(items):
        yy=y+80+row*78
        rect(x+15,yy,350,60,'#D6EBEC' if kind=='button' else '#F5F8FA')
        text(x+26,yy+18,label,18)
text(30,8,'Ескізи основних екранів EnergyForecast. Схеми, узгоджені з реалізацією.')
svg.append('</svg>');(out/'wireframes.svg').write_text(''.join(svg),encoding='utf-8');image.save(out/'wireframes.png')
