param([string]$Model='C:\Projects\PW06-stage5-evidence-20261202\build\report-model.json',[string]$Output='C:\Projects\RPZMP\tmp\pw06-isolated\PW06\docs')
$ErrorActionPreference='Stop';$m=Get-Content -LiteralPath $Model -Raw -Encoding UTF8|ConvertFrom-Json
$word=New-Object -ComObject Word.Application;$word.Visible=$false;$word.DisplayAlerts=0;$word.ScreenUpdating=$false
$doc=$word.Documents.Add();$cm=28.3464567
try {
 $sec=$doc.Sections.Item(1);$sec.PageSetup.PageWidth=21*$cm;$sec.PageSetup.PageHeight=29.7*$cm;$sec.PageSetup.TopMargin=2*$cm;$sec.PageSetup.BottomMargin=2*$cm;$sec.PageSetup.LeftMargin=2.5*$cm;$sec.PageSetup.RightMargin=2*$cm;$sec.PageSetup.HeaderDistance=0.8*$cm;$sec.PageSetup.FooterDistance=0.8*$cm;$sec.PageSetup.DifferentFirstPageHeaderFooter=-1
 $normal=$doc.Styles.Item(-1);$normal.Font.Name='Times New Roman';$normal.Font.Size=12;$normal.Font.Color=0;$normal.ParagraphFormat.LineSpacingRule=5;$normal.ParagraphFormat.LineSpacing=13.8;$normal.ParagraphFormat.SpaceAfter=6;$normal.ParagraphFormat.WidowControl=-1
 foreach($id in -2,-3){$s=$doc.Styles.Item($id);$s.Font.Name='Times New Roman';$s.Font.Size=if($id -eq -2){14}else{12};$s.Font.Bold=-1;$s.Font.Color=0;$s.ParagraphFormat.SpaceBefore=12;$s.ParagraphFormat.SpaceAfter=6;$s.ParagraphFormat.KeepWithNext=-1;$s.ParagraphFormat.PageBreakBefore=if($id -eq -2){-1}else{0}}
 function Add-P([string]$text,[int]$style=-1,[double]$size=12,[int]$align=3,[bool]$keep=$false){
  $start=$doc.Content.End-1;$r=$doc.Range($start,$start);$r.Text=$text+"`r";$r=$doc.Range($start,$start+$text.Length);$r.Style=$doc.Styles.Item($style);$r.Font.Name='Times New Roman';$r.Font.Size=$size;$r.Font.Color=0;$r.ParagraphFormat.Alignment=$align;$r.ParagraphFormat.KeepWithNext=if($keep){-1}else{0};$r.ParagraphFormat.WidowControl=-1;return $r
 }
 function Page-Break{$r=$doc.Range($doc.Content.End-1,$doc.Content.End-1);$r.InsertBreak(7)}
 function Add-Picture($im,[double]$height=0,[double]$width=0){$r=$doc.Range($doc.Content.End-1,$doc.Content.End-1);$pic=$doc.InlineShapes.AddPicture([string]$im.path,$false,$true,$r);$pic.LockAspectRatio=-1;if($height -gt 0){$pic.Height=$height*$cm};if($width -gt 0){$pic.Width=$width*$cm};$pic.AlternativeText=[string]$im.caption;return $pic}
 function Figure-Caption($im,[string]$position=''){ $ver=if($im.sourceCommit){' ['+$im.sourceCommit.Substring(0,7)+']'}else{''};$r=Add-P ("Рисунок $($im.figure) – $($im.caption)$position$ver") -1 10 1;$r.ParagraphFormat.SpaceAfter=4 }
 [void](Add-P 'МІНІСТЕРСТВО ОСВІТИ І НАУКИ УКРАЇНИ' -1 12 1)
 [void](Add-P 'НАЦІОНАЛЬНИЙ ТЕХНІЧНИЙ УНІВЕРСИТЕТ УКРАЇНИ' -1 12 1)
 [void](Add-P '«КИЇВСЬКИЙ ПОЛІТЕХНІЧНИЙ ІНСТИТУТ ІМЕНІ ІГОРЯ СІКОРСЬКОГО»' -1 12 1)
 [void](Add-P '' -1 12 1)
 $title=Add-P 'Звіт з практичної роботи 6' -1 16 1;$title.Style=$doc.Styles.Item(-63);$title.Font.Name='Times New Roman';$title.Font.Size=16;$title.Font.Bold=-1;$title.Font.Color=0;$title.ParagraphFormat.SpaceBefore=16;$title.ParagraphFormat.SpaceAfter=12
 [void](Add-P ('Дисципліна «'+$m.meta.course+'»') -1 12 1)
 [void](Add-P 'Практичні заняття 21–27' -1 12 1)
 [void](Add-P 'Тема роботи «Анімації, локальні дані й документи, тестування та підготовка релізу»' -1 12 1)
 [void](Add-P $m.meta.variant -1 12 1)
 [void](Add-P 'Застосунок EnergyForecast' -1 12 1)
 $r=Add-P 'Просунутий рівень' -1 12 1;$r.Font.Bold=-1
 [void](Add-P '' -1 12 1);[void](Add-P ('Виконала студентка групи '+$m.meta.group) -1 12 2)
 [void](Add-P $m.meta.student -1 12 2)
 $r=Add-P $m.meta.repository -1 9 2;[void]$doc.Hyperlinks.Add($r,[string]$m.meta.repository);$r.Font.Color=0;$r.Font.Underline=0
 [void](Add-P 'Перевірив' -1 12 2);[void](Add-P $m.meta.teacher -1 12 2)
 [void](Add-P ('Термін подання '+$m.meta.deadline) -1 12 2)
 [void](Add-P '' -1 12 1);[void](Add-P 'Київ 2026' -1 12 1)
 $footer=$sec.Footers.Item(1).Range;$footer.Font.Name='Times New Roman';$footer.Font.Size=10;$footer.ParagraphFormat.Alignment=1;[void]$doc.Fields.Add($footer,33)
 Page-Break
 $r=Add-P 'Зміст' -1 16 0;$r.Font.Bold=-1
 $r=$doc.Range($doc.Content.End-1,$doc.Content.End-1);$toc=$doc.TablesOfContents.Add($r,$true,1,2);$doc.Range($doc.Content.End-1,$doc.Content.End-1).InsertParagraphAfter()
 foreach($b in $m.blocks){
  switch($b.type){
   'h1' { [void](Add-P $b.text -2 14 0 $true) }
   'h2' { [void](Add-P $b.text -3 12 0 $true) }
   'p' { [void](Add-P $b.text) }
   'equation' { $r=Add-P $b.text -1 13 1;$r.Font.Name='Cambria Math';$r.ParagraphFormat.SpaceBefore=8;$r.ParagraphFormat.SpaceAfter=8 }
   'qa' { $r=Add-P $b.question -1 12 0 $true;$r.Font.Bold=-1;$r.ParagraphFormat.SpaceBefore=6;[void](Add-P $b.answer) }
   'code' {
    $r=Add-P ("Лістинг $($b.number) – $($b.caption)") -1 11 0 $true;$r.Font.Bold=-1
    $r=Add-P ($b.text.Replace("`n",[string][char]11).Replace("`r",'')) -1 9.5 0 $true;$r.Font.Name='Consolas';$r.Font.Bold=0;$r.ParagraphFormat.LineSpacingRule=0;$r.ParagraphFormat.SpaceBefore=3;$r.ParagraphFormat.SpaceAfter=3;$r.ParagraphFormat.KeepTogether=-1
    $r=Add-P ("Джерело: $($b.file), рядки $($b.lineStart)–$($b.lineEnd).") -1 9 0;$r.ParagraphFormat.SpaceAfter=7
   }
   'table' {
    $r=Add-P $b.caption -1 11 0 $true;$r.Font.Bold=-1
    $r=$doc.Range($doc.Content.End-1,$doc.Content.End-1);$t=$doc.Tables.Add($r,$b.rows.Count+1,$b.headers.Count);$t.AllowAutoFit=$false;$t.Borders.Enable=1;$t.Borders.OutsideColor=14277081;$t.Borders.InsideColor=14277081;$t.TopPadding=4;$t.BottomPadding=4;$t.LeftPadding=5;$t.RightPadding=5;$t.Range.Font.Name='Times New Roman';$t.Range.Font.Size=10.5;$t.Range.ParagraphFormat.SpaceAfter=2;$t.Range.ParagraphFormat.LineSpacingRule=0;$t.Rows.AllowBreakAcrossPages=0;$t.Rows.Item(1).HeadingFormat=-1
    for($c=1;$c -le $b.headers.Count;$c++){ $t.Columns.Item($c).Width=[double]$b.widths[$c-1]*$cm;$t.Cell(1,$c).Range.Text=[string]$b.headers[$c-1];$t.Cell(1,$c).Range.Font.Bold=-1;$t.Cell(1,$c).Shading.BackgroundPatternColor=15132390 }
    for($rr=0;$rr -lt $b.rows.Count;$rr++){for($c=0;$c -lt $b.headers.Count;$c++){$cell=$t.Cell($rr+2,$c+1);$cell.Range.Text=[string]$b.rows[$rr][$c];$cell.VerticalAlignment=1;if($b.caption.StartsWith('Таблиця 7') -and $c -eq 1){$cell.Range.Font.Name='Consolas';$cell.Range.Font.Size=8.5}}}
    [void](Add-P '')
   }
   'figures' {
    Page-Break
    if($b.lead){[void](Add-P $b.lead -1 11 3 $true)}
    $r=Add-P '' -1 2 1 $true;$start=$r.Start;$r=$doc.Range($start,$start)
    for($n=0;$n -lt $b.images.Count;$n++){$im=$b.images[$n];$pic=$doc.InlineShapes.AddPicture([string]$im.path,$false,$true,$r);$pic.LockAspectRatio=-1;$pic.Height=[double]$b.heightCm*$cm;$pic.AlternativeText=[string]$im.caption;$r=$doc.Range($pic.Range.End,$pic.Range.End);if($n -lt $b.images.Count-1){$r.InsertAfter('    ');$r.Collapse(0)}}
    for($n=0;$n -lt $b.images.Count;$n++){Figure-Caption $b.images[$n] $(if($n -eq 0){' (ліворуч)'}else{' (праворуч)'})}
    [void](Add-P '')
   }
   'wideImage' {
    if($b.image.kind -eq 'generatedPdfPage'){Page-Break}
    $r=Add-P '' -1 2 1 $true;$pic=$doc.InlineShapes.AddPicture([string]$b.image.path,$false,$true,$r);$pic.LockAspectRatio=-1;$pic.Width=16.5*$cm;$pic.AlternativeText=[string]$b.image.caption
    Figure-Caption $b.image
    [void](Add-P '')
   }
  }
 }
 $doc.Repaginate();$toc.Update();$doc.Fields.Update()|Out-Null;$doc.Repaginate();$toc.UpdatePageNumbers()
 $doc.SaveAs2((Join-Path $Output 'PW06_Report.docx'),16)
 $doc.ExportAsFixedFormat((Join-Path $Output 'PW06_Report.pdf'),17)
 $pages=$doc.ComputeStatistics(2)
 @{pages=$pages;images=$m.images.Count;physicalScreenshots=@($m.images|Where-Object kind -eq 'physicalScreenshot').Count;questions=$m.meta.questionCount;renderer='Microsoft Word16 native PDF';docx=Join-Path $Output 'PW06_Report.docx';pdf=Join-Path $Output 'PW06_Report.pdf'}|ConvertTo-Json|Set-Content 'C:\Projects\PW06-stage5-evidence-20261202\build\word-export.json' -Encoding utf8
 Write-Output "REPORT_EXPORTED pages=$pages"
} finally { $doc.Close(0);$word.Quit();[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($doc);[void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($word) }
