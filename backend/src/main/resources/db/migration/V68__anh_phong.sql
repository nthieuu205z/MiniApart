-- S5: ảnh phòng đăng công khai (cột dang_cong_khai của TOA_NHA đã có từ V65).
ALTER TABLE ANH_DINH_KEM DROP CONSTRAINT ck_anh_dinh_kem_doi_tuong_loai;
ALTER TABLE ANH_DINH_KEM
    ADD CONSTRAINT ck_anh_dinh_kem_doi_tuong_loai
        CHECK (doi_tuong_loai IN ('NGUOI_THUE', 'CHI_SO_DICH_VU', 'YEU_CAU_SUA_CHUA', 'THONG_BAO_CHUNG', 'PHONG'));
ALTER TABLE ANH_DINH_KEM ADD COLUMN thu_tu INTEGER NOT NULL DEFAULT 0;
