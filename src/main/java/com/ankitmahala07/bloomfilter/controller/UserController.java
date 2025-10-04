package com.ankitmahala07.bloomfilter.controller;

import com.ankitmahala07.bloomfilter.dto.UserRequest;
import com.ankitmahala07.bloomfilter.service.BloomFilterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {

    private final BloomFilterService bloomService;

    //private final UserRepository userRepository; - Not needed for this example but added for reference

    public UserController(BloomFilterService bloomFilterService){ //, UserRepository userRepository) {
        this.bloomService = bloomFilterService;
        //this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody UserRequest request){
        String username = request.getUsername();
        if(bloomService.mightContain(username)) {
            // double check with DB to avoid false positive
            // if (userRepository.existsByUsername(username))
            {
                return ResponseEntity.badRequest().body("Username already taken");
            }
        }
        // Safe to insert
        //userRepository.save(new UserEntity(username));
        bloomService.addUsername(username);
        return ResponseEntity.ok().body("User registered successfully");
    }
}
