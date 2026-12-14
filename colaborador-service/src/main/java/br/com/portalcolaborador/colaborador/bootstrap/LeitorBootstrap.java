package br.com.portalcolaborador.colaborador.bootstrap;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.util.*;
import java.time.LocalDate;
import jakarta.validation.Validator;
import br.com.portalcolaborador.colaborador.pessoa.dto.GerenteCreateRequest;
import br.com.portalcolaborador.colaborador.pessoa.entity.SituacaoPessoa;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
@Component @Profile("bootstrap")
public class LeitorBootstrap {
    private final Validator validator;
    private final JsonMapper json=JsonMapper.builder().enable(tools.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final Set<String> CAMPOS=Set.of("operacaoId","responsavel","nome","cpf","emailCorporativo","matricula","cargo","setorId","dataAdmissao","telefone");
    public LeitorBootstrap(Validator validator){this.validator=validator;}
    public PedidoBootstrap ler(Path arquivo,Path chave,String versao) {
        byte[] material=null;
        try {
            var node=json.readTree(lerProtegido(arquivo,16384));
            if(!node.isObject()) {throw new IllegalArgumentException();}
            for(var field:node.propertyNames()){if(!CAMPOS.contains(field)){throw new IllegalArgumentException();}}
            var dto=new GerenteCreateRequest(texto(node,"nome"),texto(node,"cpf"),texto(node,"emailCorporativo"),texto(node,"matricula"),texto(node,"cargo"),uuidOpcional(texto(node,"setorId")),LocalDate.parse(texto(node,"dataAdmissao")),texto(node,"telefone"),SituacaoPessoa.ATIVO);
            if(!validator.validate(dto).isEmpty()){throw new IllegalArgumentException();}
            material=Base64.getDecoder().decode(new String(lerProtegido(chave,128),java.nio.charset.StandardCharsets.US_ASCII).trim());
            return new PedidoBootstrap(uuid(texto(node,"operacaoId")),texto(node,"responsavel"),dto,material,versao);
        } catch(Exception ex){throw new BootstrapRejeitadoException(BootstrapRejeitadoException.Codigo.CONFIGURACAO_INVALIDA);}
        finally{if(material!=null){Arrays.fill(material,(byte)0);}}
    }
    private byte[] lerProtegido(Path path,int limite) throws java.io.IOException {
        if(path==null || !Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)){throw new IllegalArgumentException();}
        var permissions=Files.getPosixFilePermissions(path,LinkOption.NOFOLLOW_LINKS);
        if(!permissions.contains(PosixFilePermission.OWNER_READ) || permissions.stream().anyMatch(p->!Set.of(PosixFilePermission.OWNER_READ,PosixFilePermission.GROUP_READ).contains(p))){throw new IllegalArgumentException();}
        try(var input=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){
            var bytes=input.readNBytes(limite+1);if(bytes.length>limite){throw new IllegalArgumentException();}return bytes;
        }
    }
    private String texto(JsonNode node,String campo){var value=node.path(campo);if(value.isMissingNode()||value.isNull()){return null;}if(!value.isString()){throw new IllegalArgumentException();}return value.asString();}
    private UUID uuidOpcional(String value){return value==null?null:uuid(value);}
    private UUID uuid(String value){if(value==null || !value.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")){throw new IllegalArgumentException();}return UUID.fromString(value);}
}
