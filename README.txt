CANVA GAME UI - JAVA SWING

1. Eclipse: File > Import > General > Existing Projects into Workspace.
   Select root directory: thu muc CanvaGameUI sau khi giai nen ZIP.
   Finish. Mo src/game/ui/Main.java > Run As > Java Application.
   Can JDK 8 tro len (khuyen dung JDK 17/21). Khong can thu vien ngoai.
2. Chay nhanh: java -jar CanvaGameUI.jar (file JAR tai rieng).
3. New Game > chon nhan vat > Start > gameplay demo.
   ESC: pause / continue / back. G: game over demo.
   Settings: click hoac keo thanh Music / Sound. Chua co audio that.
4. Main.java: khoi tao cua so. GameUI.java: ve UI, xu ly chuot,
   phim, man hinh, du lieu nhan vat, diem va am luong.
   assets/ui: anh PNG chuyen tu Canva WEBP.
5. Tich hop gameplay: GameUI.setListener(new GameUI.Listener(){...});
   Override onStart, onPause, onResume, onQuitGame, onVolumeChanged.
   Goi showGameOver(score) khi thua. Goi setInstructions(...) de thay
   huong dan. Cac thao tac UI phai chay tren Swing EDT.
   Man PLAY hien la placeholder; thay bang gameplay cua nhom.
6. SVBK la nhan vat mau; DEMO 2 va cac chi so chi la vi du.
   Ten NAME giu nguyen. GIF goc chi co 1 frame nen nen hien tai tinh.
   Cac anh Canva la anh phang, dung lam lop nen; nut la vung tuong tac.
   Mot so noi dung dong duoc ve de, font va thanh chi so co the khac mau.
