INSERT INTO food(name,category,base_unit_id,verified,active) VALUES
('Trứng gà','Trứng',5,1,1),('Cà chua','Rau củ',1,1,1),('Dầu ăn','Gia vị',3,1,1),('Muối','Gia vị',1,1,1),
('Đậu phụ','Đậu',1,1,1),('Hành lá','Rau củ',1,1,1),('Thịt heo','Thịt cá',1,1,1),('Rau muống','Rau củ',1,1,1),
('Tỏi','Gia vị',1,1,1),('Gạo','Đồ khô',1,1,1),('Đậu phộng','Đậu',1,1,1),('Dưa chuột','Rau củ',1,1,1),
('Sữa tươi','Sữa',3,1,1),('Chuối','Trái cây',5,1,1),('Thịt gà','Thịt cá',1,1,1),('Cà rốt','Rau củ',1,1,1);
INSERT INTO food_alias(food_id,alias) VALUES (1,'Trứng'),(11,'Lạc'),(7,'Thịt lợn'),(12,'Dưa leo');
INSERT INTO recipe(name,servings,steps,published) VALUES
('Trứng rán',2,'Đánh trứng với muối. Làm nóng chảo với dầu. Đổ trứng vào, trở mặt và rán chín đều.',1),
('Trứng xào cà chua',2,'Bổ cà chua thành miếng và xào mềm với dầu. Đổ trứng đánh cùng muối vào. Đảo đều tới khi trứng chín.',1),
('Đậu phụ sốt cà chua',2,'Cắt đậu thành miếng, rán vàng. Xào mềm cà chua, nêm muối, cho đậu vào rim. Thêm hành lá.',1),
('Rau muống xào tỏi',2,'Nhặt và rửa rau. Phi tỏi với dầu, cho rau vào xào chín và nêm muối.',1),
('Dưa chuột trộn lạc',2,'Rửa và thái dưa chuột. Rang lạc, giã nhỏ rồi trộn cùng dưa chuột và chút muối.',1),
('Sinh tố chuối',2,'Bóc vỏ chuối, cắt miếng. Xay nhuyễn với sữa và chia ra hai ly.',1),
('Cà rốt xào thịt heo',2,'Thái thịt mỏng, cắt cà rốt thành sợi. Phi tỏi rồi xào thịt chín, thêm cà rốt, nêm muối và đảo đều.',1),
('Gà rang tỏi',2,'Cắt thịt gà thành miếng nhỏ. Xào với dầu, tỏi và muối tới khi chín kỹ. Thêm hành lá.',1);
INSERT INTO ingredient(recipe_id,food_id,qty) VALUES
(1,1,3),(1,3,10),(1,4,1),(2,1,2),(2,2,150),(2,3,10),(2,4,1),
(3,5,300),(3,2,200),(3,3,15),(3,4,2),(3,6,10),(4,8,300),(4,9,10),(4,3,10),(4,4,1),
(5,12,250),(5,11,40),(5,4,1),(6,14,2),(6,13,300),(7,7,200),(7,16,150),(7,9,5),(7,3,10),(7,4,1),
(8,15,300),(8,9,10),(8,3,10),(8,4,2),(8,6,10);
INSERT INTO recipe_tag(recipe_id,tag) SELECT id,'Không cay' FROM recipe;
INSERT INTO recipe_tag(recipe_id,tag) VALUES (3,'Thuần chay'),(4,'Thuần chay'),(5,'Thuần chay'),(6,'Bữa nhẹ'),(5,'Bữa nhẹ'),(1,'Nhanh'),(2,'Nhanh'),(6,'Nhanh');
