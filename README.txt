1. MySQL에서 schema.sql 코드를 모두 실행합니다. (주석은 제외해도 됩니다.)
2. src/main/resources/config.propertiles.example 파일에서 확장자 .example을 제거하여 config.properties로 변경합니다.
3. 다음 내용을 알맞게 수정합니다. (db.user, db.password)
4. api_key 위 주석에 기재된 링크를 통해 식품의약품안전처 홈페이지에 접속합니다.
5. 회원가입을 진행합니다. (회원가입 시 다른 홈페이지로 넘어가는데, 다시 링크를 통해 접속하거나 뒤로가기를 이용합니다.)
6. 로그인이 완료되면 오른쪽에 위치한 [인증키 신청] 메뉴를 클릭합니다.
7. COOK 검색 후 나오는 [조리식품의 레시피 DB] 항목을 체크 후 [OpenAPI 이용신청] 버튼을 클릭하여 API 키 신청을 완료합니다.
8. 발급받은 API 키를 config.properties 파일의 api_key 항목에 입력합니다.
9. 웹서비스를 실행합니다.
10. 회원가입 진행 후 서비스를 이용합니다.
