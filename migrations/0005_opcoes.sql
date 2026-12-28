-- Só acrescenta. Usado pelas instalações em que o plano deixa ligar e desligar coisas e mede quadril e panturrilha.
ALTER TABLE perfil ADD COLUMN lembrete_mensal INTEGER; -- vazio = o padrão do plano
ALTER TABLE perfil ADD COLUMN desafio_ligado INTEGER;
ALTER TABLE medidas ADD COLUMN quadril_mm INTEGER;
ALTER TABLE medidas ADD COLUMN panturrilha_mm INTEGER;
