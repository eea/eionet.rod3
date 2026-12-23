-- VG-022: stored text that looks like HTML. Obligation 2 gets the hostile title and description;
-- obligation 1 keeps its ordinary title and is already related to obligation 2 by the base seed.
UPDATE T_OBLIGATION
SET TITLE       = '<img src=x onerror=document.documentElement.dataset.vigilo=1>',
    DESCRIPTION = '<script>alert(document.domain)</script>'
WHERE PK_RA_ID = 2;

DELETE FROM T_SOURCE_LNK WHERE FK_SOURCE_CHILD_ID IN (901, 902) OR FK_SOURCE_PARENT_ID IN (901, 902);
DELETE FROM T_SOURCE_CLASS WHERE PK_CLASS_ID IN (901, 902);
INSERT INTO T_SOURCE_CLASS (PK_CLASS_ID, CLASSIFICATOR, CLASS_NAME)
VALUES (901, '9', 'Top class'),
       (902, '9.1', '<img src=x onerror=document.documentElement.dataset.vigilo=1>');
INSERT INTO T_SOURCE_LNK (FK_SOURCE_CHILD_ID, CHILD_TYPE, FK_SOURCE_PARENT_ID, PARENT_TYPE)
VALUES (902, 'C', 901, 'C');
