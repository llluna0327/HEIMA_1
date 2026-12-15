package com.sky.controller.admin;
import com.sky.exception.BaseException;
import com.sky.result.Result;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;



@RestController
@RequestMapping("/admin/common")
@Slf4j
public class CommonController {
    ///读取图片路径
    @Value("${sky.upload.path}")
    private String uploadPath;

    //图片访问地址前端
    @Value("${sky.upload.base-url}")
    private String baseUrl;

//    上传
    @PostMapping("/upload")
    public Result<String>upload(
            @RequestParam("file")MultipartFile file
    ){
//        判断文件不为空
        if(file.isEmpty())throw new BaseException("不能上传空文件");

        try(InputStream inputStream=file.getInputStream()){
//            读取图片内容
            BufferedImage image=ImageIO.read(inputStream);

            if (image==null){throw new BaseException("上传有效的图片内容");}

//            创建存储目录，已存在时不会重复创建
            Path directory=Paths.get(uploadPath);
            Files.createDirectories(directory);

//            使用uuid生成唯一文件名，统一保存为png
            String filename=UUID.randomUUID()+".png";

//           拼接完整的文件存储路径
            Path target=directory.resolve(filename);

//            图片编码后写入磁盘
            if(!ImageIO.write(image,"png",target.toFile())){
                throw new BaseException("图片编码失败");
            }

            String url = baseUrl+filename;

            return Result.success(url);



        }catch (IOException e){
            log.error("图片上传失败", e);
            throw new BaseException("图片上传失败");
        }
    }



}
