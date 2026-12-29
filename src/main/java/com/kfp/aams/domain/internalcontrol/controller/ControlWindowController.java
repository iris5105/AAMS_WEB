package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.domain.internalcontrol.service.ControlWindowService;
import com.kfp.aams.domain.internalcontrol.service.ControlEditService;
import java.util.List;
import com.kfp.aams.security.UserPrincipal;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class ControlWindowController {
    private final ControlWindowService service;
    private final ControlEditService edits;
    private static final String WINDOW = "/{id:w_(?:ibs(?:2[0-3]|10k)[a-z0-9_]*|icms00[abc]|batch(?:_run(?:_approval)?)?|comp_check_(?:inp|list))}";

    @GetMapping({"/views"+WINDOW,"/views/internalcontrol"+WINDOW})
    public String view(@PathVariable String id, @RequestParam(required=false) String corpGr,
                       @AuthenticationPrincipal UserPrincipal user, Model model) {
        var c = service.context(id,corpGr,user);
        var config = configuration(c,user);
        model.addAttribute("config",config);
        model.addAttribute("program",id.toUpperCase(Locale.ROOT));
        model.addAttribute("corpGr",c.corp());
        model.addAttribute("fullpgm2",c.menu()==null ? c.window().title() : c.menu().getFullpgm2());
        var labels = c.window().labels();
        model.addAttribute("controlOptionCount", c.window().options().size());
        if (!labels.isEmpty()) {
            for (String key : new String[]{"label","labelYmd","labelFYmd","labelFMm","labelYm"})
                model.addAttribute(key,labels.getFirst());
            for (int i=1;i<labels.size();i++) model.addAttribute("labelDddw"+i,labels.get(i));
            if (labels.size()>1) model.addAttribute("labelDddw",labels.get(1));
        }
        return "views/internalcontrol/" + id;
    }

    @GetMapping("/api/internalcontrol/config"+WINDOW)
    @ResponseBody
    public Map<String,Object> config(@PathVariable String id, @RequestParam(required=false) String corpGr,
                                     @AuthenticationPrincipal UserPrincipal user) {
        return configuration(service.context(id,corpGr,user),user);
    }

    private Map<String,Object> configuration(ControlWindowService.Context c, UserPrincipal user) {
        var config = service.configuration(c);
        if ("w_ibs10k".equals(c.id()) || "w_ibs20b_approval".equals(c.id()) || "w_ibs20d_approval".equals(c.id()) || "w_ibs21b_approval".equals(c.id()))
            config.put("userNm",user.getUserNm());
        if ("w_ibs21b".equals(c.id())) {
            config.put("userNm",user.getUserNm());
            String hire = user.getInYmd()==null ? "" : user.getInYmd();
            String digits=hire.replaceAll("[^0-9]","");
            config.put("hireMonth",digits.length()>=6 ? digits.substring(0,6) : "");
            config.put("hireDate",digits.length()>=8 ? digits.substring(0,8) : "");
        }
        return config;
    }

    @PostMapping("/api/internalcontrol/generate"+WINDOW)
    @ResponseBody
    public Map<String,Object> generate(@PathVariable String id, @RequestParam String corpGr,
                                       @RequestParam String ym, @RequestParam(defaultValue="") String dddw,
                                       @AuthenticationPrincipal UserPrincipal user) {
        int count = edits.generate(service.context(id,corpGr,user),user,ym,dddw);
        return Map.of("success",true,"count",count);
    }

    @PostMapping("/api/internalcontrol/save"+WINDOW)
    @ResponseBody
    public Map<String,Object> save(@PathVariable String id, @RequestParam String corpGr,
                                   @RequestBody List<ControlEditService.Change> changes,
                                   @AuthenticationPrincipal UserPrincipal user) {
        String seq = edits.save(service.context(id,corpGr,user),user,changes);
        if (id.equals("w_comp_check_inp") && seq != null) return Map.of("success",true,"seq",seq);
        return Map.of("success",true,"message","저장되었습니다.");
    }

    @GetMapping("/api/internalcontrol/companies/{id:w_ibs20b|w_ibs20b_comp}")
    @ResponseBody
    public Map<String,Object> benefitCompanies(@PathVariable String id,@RequestParam String corpGr,@RequestParam String term,
                                               @AuthenticationPrincipal UserPrincipal user) {
        return service.benefitCompanies(service.context(id,corpGr,user),term);
    }

    @GetMapping("/api/internalcontrol/list"+WINDOW)
    @ResponseBody
    public Map<String,Object> list(@PathVariable String id, @RequestParam Map<String,String> params,
                                   @AuthenticationPrincipal UserPrincipal user) {
        var context = service.context(id,params.get("corpGr"),user);
        if ("w_ibs21b".equals(id) && context.ownOnly()) {
            params = new java.util.HashMap<>(params);
            String hire = (String) configuration(context,user).get("hireMonth");
            params.put("fr_ym",hire.isBlank() ? context.workDate().substring(0,6) : hire);
        }
        return service.retrieve(context,params);
    }
}
