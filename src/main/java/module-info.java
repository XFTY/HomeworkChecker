module com.xfty.homeworkchecker {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.slf4j;
    requires org.apache.commons.io;
    requires com.alibaba.fastjson2;
    requires java.desktop;
    requires fastjson;
    requires okhttp3;
    requires org.commonmark;
    requires java.management;
    requires org.controlsfx.controls;
    // RichTextFX 富文本编辑控件及其传递依赖（均为自动模块）
    requires org.fxmisc.richtext;
    requires org.fxmisc.flowless;
    requires reactfx;
    requires org.fxmisc.undo;
    requires wellbehavedfx;


    opens com.xfty.homeworkchecker to javafx.fxml;
    opens com.xfty.homeworkchecker.controller to javafx.fxml;
    exports com.xfty.homeworkchecker;
    opens com.xfty.homeworkchecker.controller.settings to javafx.fxml;
    opens com.xfty.homeworkchecker.controller.setupWizard to javafx.fxml;
    // FXML 通过反射实例化自定义富文本编辑控件并写入属性
    opens com.xfty.homeworkchecker.service.ui.richtext to javafx.fxml;
}