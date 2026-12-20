ALTER TABLE "riesgo"."consultasBuro"
    ADD COLUMN "proveedor" varchar(24) NOT NULL DEFAULT 'BURO_B',
    ADD CONSTRAINT "uqConsultaPorProveedor" UNIQUE ("idEvaluacion", "proveedor");

ALTER TABLE "riesgo"."consultasBuro" ALTER COLUMN "proveedor" DROP DEFAULT;
