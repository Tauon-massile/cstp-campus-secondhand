package com.cstp.service;

import com.cstp.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * U06 图片服务：格式与大小校验、压缩转 JPEG、按商品编号加序号命名落盘，二进制不入库。
 */
@Service
public class ImageService {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/jpg", "image/png");
    private static final long MAX_SIZE = 2L * 1024 * 1024;

    private final Path goodsDir;

    public ImageService(@Value("${cstp.upload.goods-dir:${user.dir}/data/goods}") String goodsDir) {
        this.goodsDir = Path.of(goodsDir);
    }

    /** 处理单张图片，返回相对访问路径。 */
    public String process(Long goodsId, int seq, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException(java.util.Map.of("images", "图片不能为空"));
        }
        String type = file.getContentType();
        if (!ALLOWED.contains(type)) {
            throw new BizException(java.util.Map.of("images", "图片仅支持 JPEG 或 PNG 格式"));
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(java.util.Map.of("images", "单张图片不得超过2MB"));
        }
        BufferedImage src;
        try {
            src = ImageIO.read(file.getInputStream());
        } catch (IOException e) {
            // 文件头损坏时 ImageIO 抛 IIOException（IOException 子类），按字段错误处理，不升级为 500。
            throw new BizException(java.util.Map.of("images", "图片格式无法识别或文件已损坏"));
        }
        if (src == null) {
            throw new BizException(java.util.Map.of("images", "图片格式无法识别"));
        }
        // JPEG 不支持 alpha 通道：铺白底转为 RGB 再编码，否则写出为空文件。
        BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, src.getWidth(), src.getHeight());
        g.drawImage(src, 0, 0, null);
        g.dispose();
        Files.createDirectories(goodsDir);
        String fileName = goodsId + "_" + seq + ".jpg";
        boolean written = ImageIO.write(rgb, "jpg", goodsDir.resolve(fileName).toFile());
        if (!written) {
            throw new IOException("JPEG 编码失败");
        }
        return "/upload/goods/" + fileName;
    }
}
